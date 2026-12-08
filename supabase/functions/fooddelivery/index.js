class RequestError extends Error {}

function success(data) {
    return Response.json({ data, error: null }, { headers: { "cache-control": "no-store" } });
}

function failure(error, status = 200) {
    return Response.json({ data: null, error }, { status, headers: { "cache-control": "no-store" } });
}

async function body(request) {
    if (Number(request.headers.get("content-length")) > 16384) {
        throw new RequestError("Слишком большой запрос");
    }
    const source = await request.text();
    if (source.length > 16384) throw new RequestError("Слишком большой запрос");
    try {
        const value = JSON.parse(source);
        if (!value || typeof value !== "object" || Array.isArray(value)) throw new Error();
        return value;
    } catch {
        throw new RequestError("Некорректный JSON");
    }
}

function baseHeaders(key, authorization) {
    const headers = new Headers({ apikey: key, "content-type": "application/json" });
    if (authorization) headers.set("authorization", authorization);
    return headers;
}

export function createHandler({ url, key, fetchApi = fetch }) {
    function upstream(path, { method = "GET", token, data } = {}) {
        return fetchApi(`${url}${path}`, {
            method,
            headers: baseHeaders(key, token),
            body: data === undefined ? undefined : JSON.stringify(data),
        });
    }

    async function database(path, options) {
        const response = await upstream(`/rest/v1/${path}`, options);
        if (response.status === 401 || response.status === 403) {
            if (options?.token) throw new RequestError("Сессия истекла. Войдите снова.");
        }
        if (!response.ok) {
            console.error("FoodDelivery database returned", response.status);
            throw new Error("Database request failed");
        }
        return response.json();
    }

    function rpc(name, data, token) {
        return database(`rpc/${name}`, { method: "POST", data, token });
    }

    async function authenticate(request, registering) {
        const { email, password, name } = await body(request);
        if (typeof email !== "string" || email.trim().length > 254 || !email.trim().includes("@") ||
            typeof password !== "string" || !password || password.length > 72) {
            throw new RequestError("Проверьте email и пароль");
        }
        if (registering && (typeof name !== "string" || !name.trim() || name.trim().length > 100 || password.length < 8)) {
            throw new RequestError("Укажите имя и пароль длиной от 8 символов");
        }

        const normalizedEmail = email.trim().toLowerCase();
        const response = await upstream(registering ? "/auth/v1/signup" : "/auth/v1/token?grant_type=password", {
            method: "POST",
            data: registering
                ? { email: normalizedEmail, password, data: { name: name.trim() } }
                : { email: normalizedEmail, password },
        });
        const result = await response.json();
        if (response.status >= 500) throw new Error("Auth service unavailable");
        if (response.status === 429) throw new RequestError("Слишком много попыток. Попробуйте позже.");
        if (!response.ok) {
            if (result.error_code === "email_not_confirmed") throw new RequestError("Подтвердите адрес email по ссылке из письма");
            if (result.error_code === "email_address_not_authorized") throw new RequestError("Supabase не может отправить письмо на этот адрес");
            if (result.error_code === "weak_password") throw new RequestError("Выберите более надёжный пароль");
            if (result.error_code === "user_already_exists" || result.error_code === "email_exists") {
                throw new RequestError("На этот адрес уже зарегистрирован аккаунт");
            }
            throw new RequestError(registering ? "Не удалось зарегистрироваться" : "Неверный email или пароль");
        }
        if (!result.access_token) throw new RequestError("Проверьте почту, подтвердите email и войдите в аккаунт");
        const id = await rpc("fooddelivery_profile_id", {}, `Bearer ${result.access_token}`);
        return {
            token: result.access_token,
            user: { id, name: result.user.user_metadata?.name || "Пользователь", email: result.user.email },
        };
    }

    async function createOrder(request, token) {
        const { delivery_address: address, items } = await body(request);
        if (typeof address !== "string" || !address.trim() || address.trim().length > 300 ||
            !Array.isArray(items) || items.length < 1 || items.length > 50 || items.some((item) =>
                !item || !Number.isSafeInteger(item.food_id) || item.food_id < 1 ||
                !Number.isInteger(item.quantity) || item.quantity < 1 || item.quantity > 99)) {
            throw new RequestError("Проверьте адрес и состав заказа");
        }
        const result = await upstream("/rest/v1/rpc/fooddelivery_create_order", {
            method: "POST", token, data: { p_address: address.trim(), p_items: items },
        });
        if (result.status === 401 || result.status === 403) throw new RequestError("Сессия истекла. Войдите снова.");
        const payload = await result.json();
        if (payload.code === "22023") throw new RequestError(payload.message);
        if (!result.ok) throw new Error("Order could not be saved");
        return payload;
    }

    return async (request) => {
        const { pathname, searchParams } = new URL(request.url);
        const path = pathname.replace(/^\/(?:functions\/v1\/)?fooddelivery(?=\/|$)/, "").replace(/\/$/, "");
        const route = `${request.method} ${path}`;
        try {
            if (route === "GET /health") return success({ status: "ok" });
            if (!url || !key) throw new Error("Missing Supabase configuration");

            switch (route) {
                case "POST /api/auth/register":
                case "POST /api/auth/login":
                    return success(await authenticate(request, path.endsWith("/register")));
                case "GET /api/categories":
                    return success(await database("fooddelivery_categories?select=id,name,image_url&order=id"));
                case "GET /api/foods": {
                    const page = Number(searchParams.get("page") ?? 0);
                    const size = Number(searchParams.get("size") ?? 20);
                    if (!Number.isInteger(page) || page < 0 || page > 10000 || !Number.isInteger(size) || size < 1 || size > 50) {
                        throw new RequestError("Некорректные параметры страницы");
                    }
                    return success(await rpc("fooddelivery_menu", { p_page: page, p_size: size }));
                }
                case "GET /api/foods/search": {
                    const query = (searchParams.get("q") ?? "").trim();
                    if (!query) return success([]);
                    if (query.length > 100) throw new RequestError("Поисковый запрос слишком длинный");
                    return success(await rpc("fooddelivery_menu", { p_query: query, p_size: 50 }));
                }
                case "POST /api/orders":
                case "GET /api/orders": {
                    const token = request.headers.get("authorization");
                    if (!token || !/^Bearer \S+$/i.test(token)) throw new RequestError("Требуется вход");
                    if (request.method === "POST") return success(await createOrder(request, token));
                    return success(await database(
                        "fooddelivery_orders?select=id,delivery_address,total_price,status,created_at,items&order=created_at.desc,id.desc",
                        { token },
                    ));
                }
                default: {
                    const match = /^GET \/api\/foods\/(\d+)$/.exec(route);
                    if (match && Number.isSafeInteger(Number(match[1]))) {
                        const [food] = await rpc("fooddelivery_menu", { p_id: Number(match[1]), p_size: 1 });
                        return food ? success(food) : failure("Блюдо не найдено");
                    }
                    return failure("Маршрут не найден", 404);
                }
            }
        } catch (error) {
            if (error instanceof RequestError) return failure(error.message);
            console.error("FoodDelivery endpoint failed:", request.method, error?.name);
            return failure("Сервис временно недоступен", 503);
        }
    };
}

if (typeof Deno !== "undefined") {
    const publishedKeys = JSON.parse(Deno.env.get("SUPABASE_PUBLISHABLE_KEYS") || "{}");
    Deno.serve(createHandler({
        url: Deno.env.get("SUPABASE_URL"),
        key: publishedKeys.default || Object.values(publishedKeys)[0] || Deno.env.get("SUPABASE_ANON_KEY"),
    }));
}

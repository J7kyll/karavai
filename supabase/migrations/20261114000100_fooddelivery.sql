create table public.fooddelivery_categories (
    id integer primary key,
    name text not null,
    image_url text
);

create table public.fooddelivery_foods (
    id bigint primary key,
    category_id integer not null references public.fooddelivery_categories(id),
    name text not null,
    description text not null,
    price numeric(10, 2) not null check (price >= 0),
    weight_grams integer not null check (weight_grams > 0),
    cook_time_min integer not null check (cook_time_min > 0),
    rating numeric(2, 1) not null check (rating between 0 and 5),
    image_url text
);

create table public.fooddelivery_profiles (
    id bigint generated always as identity primary key,
    user_id uuid not null unique references auth.users(id) on delete cascade
);

create table public.fooddelivery_orders (
    id bigint generated always as identity primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    delivery_address text not null,
    total_price numeric(14, 2) not null,
    status text not null default 'pending',
    created_at timestamptz not null default now(),
    items jsonb not null
);

create index fooddelivery_orders_user_recent_idx
    on public.fooddelivery_orders (user_id, created_at desc, id desc);

alter table public.fooddelivery_categories enable row level security;
alter table public.fooddelivery_foods enable row level security;
alter table public.fooddelivery_profiles enable row level security;
alter table public.fooddelivery_orders enable row level security;

revoke all on public.fooddelivery_categories, public.fooddelivery_foods,
    public.fooddelivery_profiles, public.fooddelivery_orders from anon, authenticated;
grant select on public.fooddelivery_categories, public.fooddelivery_foods to anon, authenticated;
grant select on public.fooddelivery_orders to authenticated;

create policy fooddelivery_read_categories on public.fooddelivery_categories
    for select to anon, authenticated using (true);
create policy fooddelivery_read_foods on public.fooddelivery_foods
    for select to anon, authenticated using (true);
create policy fooddelivery_read_own_orders on public.fooddelivery_orders
    for select to authenticated using ((select auth.uid()) = user_id);

create view public.fooddelivery_menu_items with (security_invoker = true) as
select f.id, f.name, f.description, f.price, f.weight_grams, f.cook_time_min,
    f.rating, f.image_url, to_jsonb(c) as category
from public.fooddelivery_foods f
join public.fooddelivery_categories c on c.id = f.category_id;

revoke all on public.fooddelivery_menu_items from anon, authenticated;
grant select on public.fooddelivery_menu_items to anon, authenticated;

create function public.fooddelivery_menu(
    p_id bigint default null,
    p_query text default null,
    p_page integer default 0,
    p_size integer default 20
) returns jsonb
language sql stable set search_path = ''
as $$
    select coalesce(jsonb_agg(to_jsonb(item) order by item.id), '[]'::jsonb)
    from (
        select id, name, description, price, weight_grams, cook_time_min, rating, image_url, category
        from public.fooddelivery_menu_items
        where (p_id is null or id = p_id)
          and (p_query is null or strpos(lower(name || ' ' || description), lower(p_query)) > 0)
        order by id
        offset greatest(p_page, 0)::bigint * least(greatest(p_size, 1), 50)
        limit least(greatest(p_size, 1), 50)
    ) as item;
$$;

create function public.fooddelivery_profile_id() returns bigint
language plpgsql security definer set search_path = ''
as $$
declare
    current_user_id uuid := auth.uid();
    profile_id bigint;
begin
    if current_user_id is null then
        raise exception 'Требуется вход' using errcode = '42501';
    end if;
    insert into public.fooddelivery_profiles (user_id) values (current_user_id)
    on conflict (user_id) do nothing;
    select id into strict profile_id from public.fooddelivery_profiles where user_id = current_user_id;
    return profile_id;
end;
$$;

create function public.fooddelivery_create_order(p_address text, p_items jsonb) returns jsonb
language plpgsql security definer set search_path = ''
as $$
declare
    current_user_id uuid := auth.uid();
    item_count integer;
    matched_count integer;
    total numeric(14, 2);
    order_lines jsonb;
    saved public.fooddelivery_orders;
begin
    if current_user_id is null then
        raise exception 'Требуется вход' using errcode = '42501';
    end if;
    if p_address is null or length(btrim(p_address)) not between 1 and 300
        or jsonb_typeof(p_items) is distinct from 'array' then
        raise exception 'Укажите адрес и состав заказа' using errcode = '22023';
    end if;
    item_count := jsonb_array_length(p_items);
    if item_count not between 1 and 50 then
        raise exception 'В заказе должно быть от 1 до 50 позиций' using errcode = '22023';
    end if;

    select count(*), sum(food.price * line.quantity), jsonb_agg(jsonb_build_object(
        'food', to_jsonb(food), 'quantity', line.quantity, 'price_at_order', food.price
    ) order by food.id)
    into matched_count, total, order_lines
    from jsonb_to_recordset(p_items) as line(food_id bigint, quantity integer)
    join public.fooddelivery_menu_items food on food.id = line.food_id
    where line.quantity between 1 and 99;

    if matched_count <> item_count then
        raise exception 'Проверьте блюда и количество в заказе' using errcode = '22023';
    end if;

    insert into public.fooddelivery_orders (user_id, delivery_address, total_price, items)
    values (current_user_id, btrim(p_address), total, order_lines)
    returning * into saved;
    return to_jsonb(saved) - 'user_id';
end;
$$;

revoke execute on function public.fooddelivery_menu(bigint, text, integer, integer),
    public.fooddelivery_profile_id(), public.fooddelivery_create_order(text, jsonb)
    from public, anon, authenticated;
grant execute on function public.fooddelivery_menu(bigint, text, integer, integer) to anon, authenticated;
grant execute on function public.fooddelivery_profile_id(), public.fooddelivery_create_order(text, jsonb)
    to authenticated;

insert into public.fooddelivery_categories (id, name) values
    (1, 'Пицца'), (2, 'Бургеры'), (3, 'Салаты');

insert into public.fooddelivery_foods
    (id, category_id, name, description, price, weight_grams, cook_time_min, rating)
values
    (1, 1, 'Маргарита', 'Томатный соус, моцарелла и свежий базилик.', 490, 420, 18, 4.8),
    (2, 1, 'Пепперони', 'Моцарелла, томатный соус и пепперони.', 590, 460, 20, 4.9),
    (3, 2, 'Чизбургер', 'Говяжья котлета, чеддер, огурцы и соус.', 390, 260, 15, 4.7),
    (4, 2, 'Чикенбургер', 'Хрустящая курица, салат и чесночный соус.', 350, 240, 15, 4.6),
    (5, 3, 'Цезарь с курицей', 'Романо, курица, пармезан, сухарики и соус цезарь.', 360, 250, 12, 4.7),
    (6, 3, 'Греческий салат', 'Огурцы, томаты, фета, оливки и орегано.', 320, 240, 10, 4.6);

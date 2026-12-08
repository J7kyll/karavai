alter table public.fooddelivery_foods add column available boolean not null default true;
update public.fooddelivery_foods set available = false where id between 1 and 6;

create or replace view public.fooddelivery_menu_items with (security_invoker = true) as
select f.id, f.name, f.description, f.price, f.weight_grams, f.cook_time_min,
    f.rating, f.image_url, to_jsonb(c) as category
from public.fooddelivery_foods f
join public.fooddelivery_categories c on c.id = f.category_id
where f.available;

drop policy fooddelivery_read_foods on public.fooddelivery_foods;
create policy fooddelivery_read_foods on public.fooddelivery_foods
    for select to anon, authenticated using (available);

drop policy fooddelivery_read_categories on public.fooddelivery_categories;
create policy fooddelivery_read_categories on public.fooddelivery_categories
    for select to anon, authenticated
    using (exists (
        select 1 from public.fooddelivery_foods f
        where f.category_id = fooddelivery_categories.id and f.available
    ));

insert into public.fooddelivery_categories (id, name) values
    (101, 'Супы'), (102, 'Горячее'), (103, 'Выпечка'), (104, 'Сладкое'), (105, 'Напитки');

insert into public.fooddelivery_foods
    (id, category_id, name, description, price, weight_grams, cook_time_min, rating)
values
    (101, 101, 'Борщ с пампушкой', 'Свёкла, капуста и томлёная говядина. Подаём со сметаной, укропом и чесночной пампушкой.', 420, 420, 25, 4.9),
    (102, 101, 'Щи из квашеной капусты', 'Кислые щи на говяжьем бульоне с картофелем, морковью и свежей зеленью.', 380, 380, 25, 4.8),
    (103, 102, 'Вареники с картофелем', 'Вареники ручной лепки с картофелем и жареным луком. Сметану подаём отдельно.', 390, 300, 20, 4.9),
    (104, 102, 'Драники со сметаной', 'Хрустящие картофельные драники со сметаной и зелёным луком.', 360, 240, 20, 4.8),
    (105, 102, 'Голубцы в томатном соусе', 'Капустные листья с начинкой из мяса и риса, тушённые в томатном соусе.', 470, 340, 28, 4.8),
    (106, 102, 'Каша с белыми грибами', 'Рассыпчатая гречка с белыми грибами, луком и сливочным маслом.', 380, 300, 22, 4.7),
    (107, 103, 'Пирожки с капустой', 'Два печёных пирожка из дрожжевого теста с тушёной капустой.', 250, 180, 16, 4.8),
    (108, 103, 'Кулебяка с рыбой', 'Слоёный пирог с судаком, рисом и укропом.', 490, 280, 24, 4.9),
    (109, 104, 'Сырники с вареньем', 'Три творожных сырника с ложкой сметаны и брусничным вареньем.', 350, 230, 18, 4.9),
    (110, 104, 'Медовик', 'Тонкие медовые коржи и нежный сметанный крем.', 320, 160, 10, 4.8),
    (111, 105, 'Клюквенный морс', 'Клюква, вода и немного сахара. Подаём охлаждённым.', 180, 300, 8, 4.8),
    (112, 105, 'Сбитень с мёдом', 'Горячий напиток с мёдом, корицей и душистой гвоздикой.', 220, 300, 10, 4.8);

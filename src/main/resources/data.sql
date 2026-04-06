INSERT INTO category (id, name) VALUES
    (1, 'Ao the thao'),
    (2, 'Giay the thao'),
    (3, 'Dung cu tap gym')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO users (id, username, password, role, active) VALUES
    (1, 'admin', '123456', 'ADMIN', true),
    (2, 'user', '123456', 'USER', true)
ON DUPLICATE KEY UPDATE username = VALUES(username), password = VALUES(password), role = VALUES(role), active = VALUES(active);

INSERT INTO product (id, name, price, description, image, category_id, stock_quantity, featured, visible) VALUES
    (1, 'Ao bong da xanh', 299000, 'Ao bong da chat lieu thoang khi, phu hop tap luyen va thi dau.', '/images/sample-jersey.svg', 1, 25, true, true),
    (2, 'Giay chay bo BlueRun', 899000, 'Giay chay bo de mem, ho tro co chan va phu hop tap luyen hang ngay.', '/images/sample-shoes.svg', 2, 18, true, true),
    (3, 'Ta don 10kg', 450000, 'Ta don boc cao su, phu hop tap gym tai nha.', '/images/sample-dumbbell.svg', 3, 14, false, true),
    (4, 'Ao khoac training', 549000, 'Ao khoac the thao mau xanh, gon nhe va de phoi do.', '/images/sample-jacket.svg', 1, 20, true, true)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    price = VALUES(price),
    description = VALUES(description),
    image = VALUES(image),
    category_id = VALUES(category_id),
    stock_quantity = VALUES(stock_quantity),
    featured = VALUES(featured),
    visible = VALUES(visible);

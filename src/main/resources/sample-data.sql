CREATE DATABASE IF NOT EXISTS sportshop;
USE sportshop;

CREATE TABLE IF NOT EXISTS category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS product (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    price DOUBLE,
    description TEXT,
    image VARCHAR(255),
    category_id BIGINT,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(id)
);

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    order_date DATETIME,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE IF NOT EXISTS order_detail (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT,
    product_id BIGINT,
    quantity INT,
    CONSTRAINT fk_order_detail_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_order_detail_product FOREIGN KEY (product_id) REFERENCES product(id)
);

INSERT INTO category(name) VALUES ('Ao the thao'), ('Giay the thao'), ('Dung cu tap gym');

INSERT INTO users(username, password, role) VALUES
('admin', '123456', 'ADMIN'),
('user', '123456', 'USER');

INSERT INTO product(name, price, description, image, category_id) VALUES
('Ao bong da xanh', 299000, 'Ao bong da chat lieu thoang khi.', '/images/sample-jersey.svg', 1),
('Giay chay bo BlueRun', 899000, 'Giay chay bo de mem.', '/images/sample-shoes.svg', 2),
('Ta don 10kg', 450000, 'Ta don boc cao su.', '/images/sample-dumbbell.svg', 3),
('Ao khoac training', 549000, 'Ao khoac the thao mau xanh.', '/images/sample-jacket.svg', 1);
INSERT INTO categories (name, description, image_url) VALUES
('Laptops', 'High-performance laptops for work and gaming', 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=400'),
('Smartphones', 'Latest smartphones with cutting-edge technology', 'https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=400'),
('Headphones', 'Premium audio equipment and headphones', 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=400'),
('Accessories', 'Tech accessories, cables, and peripherals', 'https://images.unsplash.com/photo-1625772452859-1c03d5bf1137?w=400'),
('Tablets', 'Tablets for productivity and entertainment', 'https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=400'),
('Gaming', 'Gaming consoles and accessories', 'https://images.unsplash.com/photo-1606144042614-b2417e99c4e3?w=400');

INSERT INTO products (name, description, price, stock_quantity, image_url, category_id, rating, num_reviews) VALUES
('MacBook Pro 16"', 'Apple M3 Pro chip, 18GB RAM, 512GB SSD.', 2499.99, 15, 'https://images.unsplash.com/photo-1517336714731-489689fd1ca8?w=400', 1, 4.8, 124),
('Dell XPS 15', 'Intel i7, 16GB RAM, 512GB SSD, OLED display.', 1799.99, 20, 'https://images.unsplash.com/photo-1593642632559-0c6d3fc62b89?w=400', 1, 4.5, 89),
('ThinkPad X1 Carbon', 'Business ultrabook, Intel i7, 16GB RAM.', 1499.99, 12, 'https://images.unsplash.com/photo-1588872657578-7efd1f1555ed?w=400', 1, 4.6, 67),
('iPhone 15 Pro', 'A17 Pro chip, 256GB, Titanium design.', 1199.99, 30, 'https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=400', 2, 4.7, 203),
('Samsung Galaxy S24', 'AI-powered, 128GB, Dynamic AMOLED.', 899.99, 25, 'https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=400', 2, 4.4, 156),
('Google Pixel 8', 'Tensor G3, 128GB, best-in-class camera.', 699.99, 18, 'https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=400', 2, 4.3, 98),
('Sony WH-1000XM5', 'Industry-leading noise cancellation, 30hr battery.', 349.99, 40, 'https://images.unsplash.com/photo-1618366712010-f4ae9c647dcb?w=400', 3, 4.9, 312),
('AirPods Pro 2', 'Active noise cancellation, spatial audio.', 249.99, 50, 'https://images.unsplash.com/photo-1606220588913-b3aacb4d2f46?w=400', 3, 4.6, 187),
('Bose QC Ultra', 'Immersive audio, world-class noise cancellation.', 429.99, 22, 'https://images.unsplash.com/photo-1546435770-a3e426bf472b?w=400', 3, 4.7, 145),
('USB-C Hub 7-in-1', 'HDMI 4K, USB 3.0, SD card reader.', 49.99, 100, 'https://images.unsplash.com/photo-1625842268584-8f3296236761?w=400', 4, 4.2, 76),
('Mechanical Keyboard', 'RGB backlit, Cherry MX switches, wireless.', 129.99, 35, 'https://images.unsplash.com/photo-1601445638532-3c6f6c3aa1d6?w=400', 4, 4.5, 92),
('iPad Air M2', 'M2 chip, 10.9" Liquid Retina, 128GB.', 599.99, 28, 'https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?w=400', 5, 4.6, 134),
('Samsung Galaxy Tab S9', 'Snapdragon 8 Gen 2, 11" AMOLED, S Pen.', 449.99, 20, 'https://images.unsplash.com/photo-1632882765546-1ee75f53becb?w=400', 5, 4.4, 88),
('PlayStation 5', 'Next-gen gaming, 825GB SSD, 4K gaming.', 499.99, 10, 'https://images.unsplash.com/photo-1606144042614-b2417e99c4e3?w=400', 6, 4.8, 256),
('Nintendo Switch OLED', '7-inch OLED screen, 64GB.', 349.99, 30, 'https://images.unsplash.com/photo-1578303512597-81e6cc155b3e?w=400', 6, 4.7, 198),
('Wireless Mouse MX3', 'Ergonomic, multi-device, USB-C charging.', 79.99, 60, 'https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?w=400', 4, 4.3, 112);

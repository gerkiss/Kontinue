-- Test data for Books table
-- Designed to test multi-field sorting with NULL values
-- Fields: title, isbn, published_date, price (nullable), page_count, author_id

INSERT INTO books (id, title, isbn, published_date, price, page_count, author_id) VALUES
-- Books by Alice Johnson (author_id: 1)
(1, 'The Great Adventure', '978-0-123456-01-1', '2020-05-15', 29.99, 450, 1),
(2, 'Silent Whispers', '978-0-123456-02-8', '2018-03-20', 24.99, 320, 1),
(3, 'Beyond the Horizon', '978-0-123456-03-5', '2022-11-10', NULL, 380, 1), -- NULL price

-- Books by Bob Smith (author_id: 2)
(4, 'Mystery of the Lost City', '978-0-123456-04-2', '2019-07-05', 34.99, 520, 2),
(5, 'Ancient Secrets', '978-0-123456-05-9', '2021-02-28', 19.99, 280, 2),

-- Books by Charlie Brown (author_id: 3)
(6, 'Winter Tales', '978-0-123456-06-6', '2015-12-01', 27.50, 410, 3),
(7, 'Summer Dreams', '978-0-123456-07-3', '2016-06-15', NULL, 395, 3), -- NULL price
(8, 'Autumn Leaves', '978-0-123456-08-0', '2017-09-22', 22.99, 360, 3),

-- Books by Diana Prince (author_id: 4)
(9, 'Digital Revolution', '978-0-123456-09-7', '2023-01-15', 39.99, 550, 4),
(10, 'AI and Society', '978-0-123456-10-3', '2023-08-20', 44.99, 600, 4),

-- Books by Ethan Hunt (author_id: 5)
(11, 'Espionage 101', '978-0-123456-11-0', '2020-10-10', NULL, 290, 5), -- NULL price
(12, 'Mission Impossible', '978-0-123456-12-7', '2022-04-05', 29.99, 340, 5),

-- Books by Fiona Green (author_id: 6)
(13, 'Australian Wildlife', '978-0-123456-13-4', '2019-11-30', 35.00, 480, 6),
(14, 'Outback Stories', '978-0-123456-14-1', '2021-05-18', 28.99, 420, 6),

-- Books by George Lucas (author_id: 7)
(15, 'Space Opera', '978-0-123456-15-8', '1977-05-25', 49.99, 800, 7),
(16, 'Empire of Dreams', '978-0-123456-16-5', '1980-05-21', NULL, 750, 7), -- NULL price

-- Books by Helen Mirren (author_id: 8)
(17, 'Royal Secrets', '978-0-123456-17-2', '2018-09-12', 32.99, 390, 8),

-- Books by Ivan Petrov (author_id: 9)
(18, 'Russian Legends', '978-0-123456-18-9', '2019-01-20', 26.50, 440, 9),
(19, 'Siberian Tales', '978-0-123456-19-6', '2020-12-05', NULL, 370, 9), -- NULL price

-- Books by Jane Doe (author_id: 10)
(20, 'Unknown Paths', '978-0-123456-20-2', '2023-03-15', 18.99, 250, 10),

-- Books by Kevin Hart (author_id: 11)
(21, 'Laugh Out Loud', '978-0-123456-21-9', '2021-08-10', 22.99, 310, 11),
(22, 'Comedy Central', '978-0-123456-22-6', '2022-10-15', 24.99, 295, 11),

-- Books by Maria Garcia (author_id: 12)
(23, 'Spanish Heritage', '978-0-123456-23-3', '2018-04-22', 31.50, 460, 12),
(24, 'Mediterranean Dreams', '978-0-123456-24-0', '2020-07-08', NULL, 420, 12), -- NULL price

-- Books by Mario Rossi (author_id: 13)
(25, 'Italian Cuisine', '978-0-123456-25-7', '2019-05-12', 38.99, 520, 13),

-- Books by Mark Thompson (author_id: 14)
(26, 'Business Strategies', '978-0-123456-26-4', '2022-02-20', 45.00, 380, 14),
(27, 'Leadership Guide', '978-0-123456-27-1', '2023-06-30', 42.50, 410, 14),

-- Books by Nora Roberts (author_id: 15)
(28, 'Romantic Escapes', '978-0-123456-28-8', '2017-02-14', 21.99, 340, 15),
(29, 'Love Stories', '978-0-123456-29-5', '2019-02-14', 23.99, 360, 15),
(30, 'Heartfelt Moments', '978-0-123456-30-1', '2021-02-14', NULL, 330, 15), -- NULL price

-- Books by Oscar Wilde (author_id: 16)
(31, 'Modern Classics', '978-0-123456-31-8', '2024-01-10', 19.99, 280, 16),

-- Books by Paul Anderson (author_id: 17)
(32, 'German Engineering', '978-0-123456-32-5', '2020-03-18', 48.50, 640, 17),

-- Books by Quinn Taylor (author_id: 18)
(33, 'Alpine Adventures', '978-0-123456-33-2', '2021-07-25', 33.99, 470, 18),
(34, 'Mountain Peaks', '978-0-123456-34-9', '2023-04-12', NULL, 390, 18), -- NULL price

-- Books by Rachel Green (author_id: 19)
(35, 'Fashion Forward', '978-0-123456-35-6', '2022-09-05', 36.99, 350, 19),

-- Books by Sam Wilson (author_id: 20)
(36, 'French Cuisine', '978-0-123456-36-3', '2023-11-20', 52.99, 580, 20),

-- Additional books for testing edge cases
-- Same title prefix (for testing title sorting)
(37, 'The Art of War', '978-0-123456-37-0', '2020-01-01', 25.00, 300, 1),
(38, 'The Art of Peace', '978-0-123456-38-7', '2020-01-01', 25.00, 300, 2),
(39, 'The Art of Living', '978-0-123456-39-4', '2020-01-01', 25.00, 300, 3),

-- Same published date, different prices (including NULL)
(40, 'Bestseller 2023 A', '978-0-123456-40-0', '2023-12-01', 30.00, 400, 4),
(41, 'Bestseller 2023 B', '978-0-123456-41-7', '2023-12-01', NULL, 400, 5),
(42, 'Bestseller 2023 C', '978-0-123456-42-4', '2023-12-01', 35.00, 400, 6),

-- Very short and very long books
(43, 'Quick Read', '978-0-123456-43-1', '2022-05-15', 9.99, 100, 7),
(44, 'Epic Saga', '978-0-123456-44-8', '2021-11-28', NULL, 1200, 8), -- NULL price

-- Same page count, different prices
(45, 'Standard Book A', '978-0-123456-45-5', '2023-07-01', 29.99, 350, 9),
(46, 'Standard Book B', '978-0-123456-46-2', '2023-07-01', 34.99, 350, 10),
(47, 'Standard Book C', '978-0-123456-47-9', '2023-07-01', NULL, 350, 11), -- NULL price

-- Price extremes
(48, 'Budget Book', '978-0-123456-48-6', '2023-02-10', 5.99, 200, 12),
(49, 'Premium Edition', '978-0-123456-49-3', '2023-02-10', 99.99, 700, 13),
(50, 'Free Digital', '978-0-123456-50-9', '2023-02-10', NULL, 250, 14); -- NULL price

-- Test data for Reviews table
-- Designed to test multi-field sorting with timestamps
-- Fields: reviewer_name, rating, comment, created_at, book_id

INSERT INTO reviews (id, reviewer_name, rating, comment, created_at, book_id) VALUES
-- Reviews for "The Great Adventure" (book_id: 1)
(1, 'John Reader', 5, 'Absolutely fantastic! Could not put it down.', '2020-06-01 10:30:00', 1),
(2, 'Sarah Bookworm', 4, 'Great story, minor pacing issues.', '2020-06-15 14:20:00', 1),
(3, 'Mike Critic', 5, 'A masterpiece of modern literature.', '2020-07-01 09:15:00', 1),

-- Reviews for "Silent Whispers" (book_id: 2)
(4, 'Emma Wilson', 3, 'Interesting concept but execution could be better.', '2018-04-10 11:00:00', 2),
(5, 'Tom Hardy', 4, 'Enjoyed it overall, good character development.', '2018-05-20 16:45:00', 2),

-- Reviews for "Beyond the Horizon" (book_id: 3)
(6, 'Lisa Chen', 5, 'Mind-blowing ending! Did not see that coming.', '2022-12-01 13:30:00', 3),
(7, 'David Kim', 5, 'One of the best books I read this year.', '2022-12-15 10:00:00', 3),
(8, 'Anna Smith', 4, 'Really good, highly recommend.', '2023-01-05 15:20:00', 3),

-- Reviews for "Mystery of the Lost City" (book_id: 4)
(9, 'Robert Jones', 5, 'Perfect blend of mystery and adventure.', '2019-08-01 12:00:00', 4),
(10, 'Maria Rodriguez', 5, 'Could not stop reading!', '2019-08-20 14:30:00', 4),
(11, 'Chris Evans', 4, 'Very entertaining mystery novel.', '2019-09-10 09:45:00', 4),
(12, 'Jennifer Lee', 5, 'Brilliant plot twists throughout.', '2019-10-05 11:15:00', 4),

-- Reviews for "Ancient Secrets" (book_id: 5)
(13, 'Alex Turner', 3, 'Decent read but felt rushed at the end.', '2021-03-15 10:30:00', 5),
(14, 'Sophie Martin', 4, 'Good historical fiction with great detail.', '2021-04-01 13:00:00', 5),

-- Reviews for "Winter Tales" (book_id: 6)
(15, 'Oliver Brown', 5, 'Beautiful prose and captivating stories.', '2016-01-10 15:45:00', 6),
(16, 'Emily White', 4, 'Cozy winter read, perfect for the season.', '2016-02-14 11:20:00', 6),
(17, 'James Taylor', 5, 'Magical and enchanting collection.', '2016-03-20 09:30:00', 6),

-- Reviews for "Summer Dreams" (book_id: 7)
(18, 'Sophia Garcia', 4, 'Light and enjoyable summer reading.', '2016-07-15 14:00:00', 7),
(19, 'Daniel Wilson', 3, 'Pleasant but forgettable.', '2016-08-22 10:15:00', 7),

-- Reviews for "Autumn Leaves" (book_id: 8)
(20, 'Grace Anderson', 5, 'Perfect autumn atmosphere, loved every page.', '2017-10-30 12:45:00', 8),
(21, 'William Thomas', 4, 'Well-written and atmospheric.', '2017-11-15 16:20:00', 8),

-- Reviews for "Digital Revolution" (book_id: 9)
(22, 'Nathan Clark', 5, 'Essential reading for anyone in tech.', '2023-02-01 09:00:00', 9),
(23, 'Victoria Hall', 5, 'Incredibly insightful and well-researched.', '2023-02-20 11:30:00', 9),
(24, 'Lucas Wright', 4, 'Informative but a bit technical for casual readers.', '2023-03-10 14:15:00', 9),

-- Reviews for "AI and Society" (book_id: 10)
(25, 'Olivia Moore', 5, 'Thought-provoking examination of AI ethics.', '2023-09-05 10:45:00', 10),
(26, 'Ethan Davis', 5, 'Must-read for understanding AI impact.', '2023-09-25 13:20:00', 10),
(27, 'Ava Martinez', 4, 'Comprehensive coverage of the topic.', '2023-10-15 15:00:00', 10),
(28, 'Noah Lopez', 5, 'Brilliant analysis of AI challenges.', '2023-11-01 09:30:00', 10),

-- Reviews for "Espionage 101" (book_id: 11)
(29, 'Mia Robinson', 4, 'Fun and entertaining spy thriller.', '2020-11-15 12:00:00', 11),
(30, 'Liam Walker', 3, 'Good but predictable in places.', '2020-12-01 14:30:00', 11),

-- Reviews for "Mission Impossible" (book_id: 12)
(31, 'Isabella Young', 5, 'Action-packed from start to finish!', '2022-05-10 11:15:00', 12),
(32, 'Jackson King', 4, 'Great action sequences and plot.', '2022-06-20 15:45:00', 12),
(33, 'Amelia Scott', 5, 'Edge-of-your-seat excitement!', '2022-07-15 10:00:00', 12),

-- Reviews for "Australian Wildlife" (book_id: 13)
(34, 'Logan Green', 5, 'Stunning photography and informative text.', '2020-01-15 13:30:00', 13),
(35, 'Chloe Adams', 4, 'Great introduction to Australian fauna.', '2020-02-28 11:00:00', 13),

-- Reviews for "Space Opera" (book_id: 15)
(36, 'Mason Baker', 5, 'A timeless classic, revolutionary for its time.', '1977-06-15 10:00:00', 15),
(37, 'Harper Nelson', 5, 'Changed the genre forever.', '1977-07-04 14:20:00', 15),
(38, 'Evelyn Carter', 5, 'Still holds up after all these years.', '2020-05-25 09:30:00', 15),

-- Reviews for same book, same rating, different timestamps (for timestamp sorting)
(39, 'Aiden Mitchell', 4, 'Good read, worth the time.', '2023-01-01 08:00:00', 20),
(40, 'Ella Perez', 4, 'Enjoyable story with good pacing.', '2023-01-01 12:00:00', 20),
(41, 'Sebastian Roberts', 4, 'Well-written and engaging.', '2023-01-01 18:00:00', 20),

-- Reviews spanning different ratings for same book
(42, 'Scarlett Turner', 1, 'Did not enjoy this at all.', '2023-05-10 10:00:00', 31),
(43, 'Jack Phillips', 2, 'Below expectations.', '2023-05-11 11:00:00', 31),
(44, 'Aria Campbell', 3, 'It was okay, nothing special.', '2023-05-12 12:00:00', 31),
(45, 'Henry Parker', 4, 'Pretty good overall.', '2023-05-13 13:00:00', 31),
(46, 'Luna Evans', 5, 'Absolutely loved it!', '2023-05-14 14:00:00', 31),

-- Reviews with same name prefix (for name sorting)
(47, 'Alex Anderson', 5, 'Outstanding work!', '2023-08-01 09:00:00', 36),
(48, 'Alexander Andrews', 4, 'Very good, recommended.', '2023-08-02 10:00:00', 36),
(49, 'Alexandra Armstrong', 5, 'Exceptional quality!', '2023-08-03 11:00:00', 36),

-- Reviews on same date, different times
(50, 'Benjamin Bailey', 5, 'Morning read - loved it!', '2024-01-15 06:00:00', 40),
(51, 'Charlotte Bell', 4, 'Afternoon review - quite good.', '2024-01-15 14:00:00', 40),
(52, 'Dylan Brooks', 5, 'Evening thoughts - brilliant!', '2024-01-15 22:00:00', 40),

-- Reviews for testing edge cases with multiple books
(53, 'Zoe Cooper', 5, 'First review chronologically.', '2015-01-01 00:00:00', 1),
(54, 'Aaliyah Cox', 1, 'Most critical review.', '2023-12-31 23:59:59', 16),

-- Reviews with identical data except ID (for testing ID-based cursor)
(55, 'Sam Stevens', 3, 'Standard review.', '2023-06-15 12:00:00', 25),
(56, 'Sam Stevens', 3, 'Standard review.', '2023-06-15 12:00:00', 25),
(57, 'Sam Stevens', 3, 'Standard review.', '2023-06-15 12:00:00', 25),

-- Additional diverse reviews
(58, 'Riley Reed', 4, 'Good storytelling and characters.', '2022-08-10 15:30:00', 23),
(59, 'Grayson Gray', 5, 'Exceeded all expectations!', '2022-09-15 11:45:00', 26),
(60, 'Violet Hill', 4, 'Solid entry in the series.', '2023-04-20 13:15:00', 35);

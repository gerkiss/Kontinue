-- Test data for Authors table
-- Designed to test multi-field sorting with various patterns
-- Fields: name, country, birth_date, rating

INSERT INTO authors (id, aname, country, birth_date, rating) VALUES
-- Group 1: High ratings, different countries
(1, 'Alice Johnson', 'USA', '1975-03-15', 4.8),
(2, 'Bob Smith', 'UK', '1980-07-22', 4.7),
(3, 'Charlie Brown', 'Canada', '1965-11-30', 4.9),

-- Group 2: Medium ratings, diverse birth dates
(4, 'Diana Prince', 'USA', '1990-02-14', 4.2),
(5, 'Ethan Hunt', 'UK', '1985-06-10', 4.3),
(6, 'Fiona Green', 'Australia', '1978-09-05', 4.1),

-- Group 3: Same rating, different names (for testing secondary sort)
(7, 'George Lucas', 'USA', '1944-05-14', 4.5),
(8, 'Helen Mirren', 'UK', '1945-07-26', 4.5),
(9, 'Ivan Petrov', 'Russia', '1945-01-01', 4.5),

-- Group 4: Low ratings
(10, 'Jane Doe', 'Canada', '1992-12-25', 3.8),
(11, 'Kevin Hart', 'USA', '1979-07-06', 3.9),

-- Group 5: Same name prefix for testing string sorting
(12, 'Maria Garcia', 'Spain', '1970-04-20', 4.6),
(13, 'Mario Rossi', 'Italy', '1972-08-15', 4.4),
(14, 'Mark Thompson', 'USA', '1968-10-30', 4.2),

-- Group 6: Edge cases - very old and very new authors
(15, 'Nora Roberts', 'USA', '1950-10-10', 4.7),
(16, 'Oscar Wilde', 'Ireland', '1995-03-12', 3.5),

-- Group 7: Same country, different ratings (for testing country+rating sort)
(17, 'Paul Anderson', 'Germany', '1960-05-05', 4.0),
(18, 'Quinn Taylor', 'Germany', '1975-08-20', 4.3),
(19, 'Rachel Green', 'Germany', '1982-11-11', 4.6),

-- Group 8: Zero and perfect ratings for edge cases
(20, 'Sam Wilson', 'France', '1988-01-30', 5.0);

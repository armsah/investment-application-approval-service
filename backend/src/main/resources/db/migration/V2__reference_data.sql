INSERT INTO category(name)
VALUES ('IT'), ('Operations'), ('People');

INSERT INTO cost_center(name, category_id)
SELECT 'Infrastructure', id
FROM category
WHERE name='IT';

INSERT INTO cost_center(name, category_id)
SELECT 'Software', id
FROM category
WHERE name='IT';

INSERT INTO cost_center(name, category_id)
SELECT 'Facilities', id
FROM category
WHERE name='Operations';

INSERT INTO cost_center(name, category_id)
SELECT 'Training', id
FROM category
WHERE name='People';
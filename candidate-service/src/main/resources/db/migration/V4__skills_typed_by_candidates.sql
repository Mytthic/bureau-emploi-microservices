-- The candidates now type their skills. These are only suggestions, in the language of the website.
UPDATE skill SET name = 'Teamwork' WHERE name = 'Travail en équipe'
    AND NOT EXISTS (SELECT 1 FROM skill WHERE lower(name) = 'teamwork');

INSERT INTO skill (id, name)
SELECT gen_random_uuid(), s.name
FROM (VALUES ('Accounting'), ('Android'), ('Arabic'), ('AutoCAD'), ('C'), ('C++'), ('C#'), ('Cooking'), ('CSS'),
             ('Customer service'), ('Data analysis'), ('Digital marketing'), ('Driving licence'), ('Electricity'),
             ('English'), ('First aid'), ('French'), ('Graphic design'), ('HTML'), ('Kubernetes'), ('Leadership'),
             ('Linux'), ('Machine learning'), ('Mechanics'), ('MongoDB'), ('Node.js'), ('Nursing'), ('Photoshop'),
             ('PHP'), ('Plumbing'), ('Project management'), ('Sales'), ('Sewing'), ('Stock management'),
             ('Time management'), ('Translation'), ('TypeScript'), ('UX design'), ('Welding'), ('Word')) AS s(name)
WHERE NOT EXISTS (SELECT 1 FROM skill WHERE lower(skill.name) = lower(s.name));

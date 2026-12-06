-- Caso API4: catálogo grande, para que se note el efecto de pedir una página sin límite.
-- Va en las dos versiones del caso (vulnerable y corregida), así que no forma parte del diff.
--
-- Añade 100.000 productos ficticios a los 8 de los datos iniciales. Los id continúan
-- a partir del 9, porque V2 ya ajustó la secuencia.
INSERT INTO productos (nombre, descripcion, precio, stock)
SELECT 'Producto de catálogo ' || n,
       'Producto ficticio generado para el caso API4 (número ' || n || ')',
       (n % 200) + 0.99,
       100
FROM generate_series(1, 100000) AS n;

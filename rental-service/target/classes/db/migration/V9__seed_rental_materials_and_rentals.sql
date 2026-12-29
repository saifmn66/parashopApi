-- Idempotent seed migration for ParaShop Medical Equipment Rental (Location de matériel médical).
-- Image URLs use stable placehold.co placeholders clearly labeled per equipment type;
-- replace with verified CDN/local assets in production.

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Fauteuil roulant manuel',
    'Fauteuil roulant manuel pliant en acier chromé avec repose-pieds amovibles, accoudoirs relevables et freins de parking ergonomiques. Adapté à un usage intérieur et extérieur.',
    'Invacare',
    'Mobilité',
    'https://placehold.co/600x400/E8F4F8/1A5276?text=Fauteuil+Roulant+Manuel',
    15.00, 90.00, 320.00, 150.00, 20, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Fauteuil roulant manuel');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Chariot de transfert médical',
    'Chariot de transfert médical à hauteur réglable hydrauliquement avec barrières de sécurité rabattables et roulettes multidirectionnelles à freins centralisés.',
    'Hill-Rom',
    'Transfert',
    'https://placehold.co/600x400/EBF5FB/1B4F72?text=Chariot+de+Transfert',
    25.00, 150.00, 550.00, 300.00, 10, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Chariot de transfert médical');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Lit médicalisé électrique',
    'Lit médicalisé électrique 3 fonctions (relève-buste, relève-jambes, hauteur variable) avec télécommande, barrières latérales escamotables et potence incluse.',
    'Winncare',
    'Hospitalisation à domicile',
    'https://placehold.co/600x400/EAFAF1/145A32?text=Lit+Medicalise+Electrique',
    40.00, 240.00, 880.00, 500.00, 5, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Lit médicalisé électrique');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Déambulateur médical',
    'Déambulateur pliant en aluminium léger avec embouts antidérapants, poignées anatomiques et hauteur réglable pour une aide à la marche sécurisée.',
    'Thuasne',
    'Aide à la marche',
    'https://placehold.co/600x400/FEF9E7/7D6608?text=Deambulateur+Medical',
    8.00, 48.00, 170.00, 60.00, 15, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Déambulateur médical');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Béquilles médicales',
    'Paire de cannes anglaises (béquilles) réglables en hauteur avec appui-avant-bras ergonomique et embouts renforcés antidérapants.',
    'FDI France Médical',
    'Aide à la marche',
    'https://placehold.co/600x400/F4ECF7/4A235A?text=Bequilles+Medicales',
    5.00, 30.00, 100.00, 40.00, 30, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Béquilles médicales');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Matelas anti-escarres',
    'Matelas à air motorisé à pression alternée pour la prévention et le traitement des escarres. Livré avec compresseur silencieux et housse imperméable respirante.',
    'Systam',
    'Hospitalisation à domicile',
    'https://placehold.co/600x400/FDEDEC/78281F?text=Matelas+Anti-Escarres',
    12.00, 72.00, 260.00, 120.00, 8, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Matelas anti-escarres');

INSERT INTO rental_materials (
    name, description, brand, category, image_url,
    daily_price, weekly_price, monthly_price, deposit_amount, total_quantity, active
)
SELECT
    'Lève-personne médical',
    'Lève-personne électrique mobile sur roulettes avec sangle de transfert universelle, batterie rechargeable et système de descente d''urgence manuel.',
    'Arjo',
    'Transfert',
    'https://placehold.co/600x400/E8F6F3/0E6251?text=Leve-Personne+Medical',
    35.00, 210.00, 780.00, 450.00, 4, b'1'
WHERE NOT EXISTS (SELECT 1 FROM rental_materials WHERE name = 'Lève-personne médical');

-- Seed sample physical units (optional tracking) for the first two high-value items
INSERT INTO rental_material_units (material_id, serial_number, condition_note, status)
SELECT m.id, u.serial_number, u.condition_note, u.status
FROM rental_materials m
JOIN (
    SELECT 'Lit médicalisé électrique' AS mat_name, 'LIT-2026-001' AS serial_number, 'Bon état, révision complète' AS condition_note, 'RENTED' AS status
    UNION ALL SELECT 'Lit médicalisé électrique', 'LIT-2026-002', 'Neuf', 'AVAILABLE'
    UNION ALL SELECT 'Lit médicalisé électrique', 'LIT-2026-003', 'Bon état', 'AVAILABLE'
    UNION ALL SELECT 'Lève-personne médical', 'LP-2026-001', 'Batterie remplacée en 2026', 'AVAILABLE'
    UNION ALL SELECT 'Lève-personne médical', 'LP-2026-002', 'Révision électrique en cours', 'MAINTENANCE'
) u ON m.name = u.mat_name
WHERE NOT EXISTS (SELECT 1 FROM rental_material_units existing WHERE existing.serial_number = u.serial_number);

-- Seed sample rentals across all statuses with consistent non-overlapping/in-stock quantities.
-- Guarded so re-running or applying on non-empty rentals table will not duplicate test records.
INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-001',
    m.id,
    2,
    DATE_SUB(CURDATE(), INTERVAL 40 DAY),
    DATE_SUB(CURDATE(), INTERVAL 34 DAY),
    15.00, 180.00, 300.00, 'COMPLETED',
    'Location terminée et matériel retourné en bon état.',
    NULL
FROM rental_materials m
WHERE m.name = 'Fauteuil roulant manuel'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-001' AND status = 'COMPLETED');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-002',
    m.id,
    1,
    DATE_SUB(CURDATE(), INTERVAL 5 DAY),
    DATE_ADD(CURDATE(), INTERVAL 10 DAY),
    40.00, 560.00, 500.00, 'ACTIVE',
    'Livré à domicile, télécommande vérifiée.',
    NULL
FROM rental_materials m
WHERE m.name = 'Lit médicalisé électrique'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-002' AND status = 'ACTIVE');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-003',
    m.id,
    2,
    DATE_ADD(CURDATE(), INTERVAL 3 DAY),
    DATE_ADD(CURDATE(), INTERVAL 9 DAY),
    8.00, 96.00, 120.00, 'CONFIRMED',
    'Réservation confirmée par l''administrateur.',
    NULL
FROM rental_materials m
WHERE m.name = 'Déambulateur médical'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-003' AND status = 'CONFIRMED');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-004',
    m.id,
    3,
    DATE_ADD(CURDATE(), INTERVAL 5 DAY),
    DATE_ADD(CURDATE(), INTERVAL 11 DAY),
    5.00, 90.00, 120.00, 'PENDING',
    'En attente de validation.',
    DATE_ADD(NOW(), INTERVAL 24 HOUR)
FROM rental_materials m
WHERE m.name = 'Béquilles médicales'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-004' AND status = 'PENDING');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-005',
    m.id,
    1,
    DATE_SUB(CURDATE(), INTERVAL 12 DAY),
    DATE_SUB(CURDATE(), INTERVAL 2 DAY),
    12.00, 120.00, 120.00, 'OVERDUE',
    'Date de retour dépassée, relance client à effectuer.',
    NULL
FROM rental_materials m
WHERE m.name = 'Matelas anti-escarres'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-005' AND status = 'OVERDUE');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-001',
    m.id,
    1,
    DATE_ADD(CURDATE(), INTERVAL 15 DAY),
    DATE_ADD(CURDATE(), INTERVAL 18 DAY),
    25.00, 100.00, 300.00, 'CANCELLED',
    'Annulé par le client.',
    NULL
FROM rental_materials m
WHERE m.name = 'Chariot de transfert médical'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-001' AND status = 'CANCELLED');

INSERT INTO rentals (
    customer_id, material_id, quantity, start_date, end_date,
    daily_price_at_booking, total_price, deposit_amount, status, notes, expires_at
)
SELECT
    'seed-customer-006',
    m.id,
    1,
    DATE_SUB(CURDATE(), INTERVAL 20 DAY),
    DATE_SUB(CURDATE(), INTERVAL 17 DAY),
    35.00, 140.00, 450.00, 'REJECTED',
    'Refusé car pièce justificative manquante.',
    NULL
FROM rental_materials m
WHERE m.name = 'Lève-personne médical'
  AND NOT EXISTS (SELECT 1 FROM rentals WHERE customer_id = 'seed-customer-006' AND status = 'REJECTED');

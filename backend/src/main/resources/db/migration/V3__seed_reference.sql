-- ============================================================================
-- NovaCart — Reference Categories, Curated Product Catalog & Promo Coupons
-- ============================================================================

INSERT INTO categories (name, slug, description)
VALUES
    ('Electronics', 'electronics', 'Wireless audio, monitors, mechanical keyboards, and smart gadgets.'),
    ('Fashion', 'fashion', 'Everyday minimalist apparel, outerwear, and leather carry goods.'),
    ('Home & Living', 'home-living', 'Ergonomic desk accessories, lighting, and smart home essentials.'),
    ('Fitness & Gear', 'fitness-gear', 'Performance wearables, hydration bottles, and recovery equipment.'),
    ('Accessories', 'accessories', 'USB-C hubs, sleeves, travel organizers, and power banks.');

INSERT INTO products (sku, name, slug, category_id, description, unit_price, cost_price, stock_quantity, image_url, featured, active)
VALUES
    ('NC-EL-101', 'AeroPulse ANC Wireless Headphones', 'aeropulse-anc-headphones',
     (SELECT id FROM categories WHERE slug = 'electronics'),
     'Hybrid active noise cancellation, 45-hour battery life, multipoint Bluetooth 5.4, and studio-tuned 40mm drivers.',
     249.00, 128.00, 64, 'https://images.unsplash.com/photo-1505740420928-5e560c06d30e?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-EL-102', 'Kinetix 75% Mechanical Keyboard', 'kinetix-mechanical-keyboard',
     (SELECT id FROM categories WHERE slug = 'electronics'),
     'CNC aluminum gasket-mounted wireless mechanical keyboard with hot-swappable tactile switches and PBT keycaps.',
     159.00, 82.00, 48, 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-EL-103', 'Lumina 27" 4K USB-C Creator Monitor', 'lumina-4k-monitor',
     (SELECT id FROM categories WHERE slug = 'electronics'),
     'Factory-calibrated 99% DCI-P3 IPS panel with 90W USB-C power delivery and ergonomic height-adjustable stand.',
     499.00, 315.00, 22, 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-EL-104', 'PulseCast Studio USB Condenser Mic', 'pulsecast-usb-mic',
     (SELECT id FROM categories WHERE slug = 'electronics'),
     'Broadcast-grade cardioid condenser microphone with built-in DSP noise gate and zero-latency headphone monitoring.',
     119.00, 56.00, 75, 'https://images.unsplash.com/photo-1590602847861-f357a9332bbc?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-FA-201', 'NordicWool Everyday Overshirt', 'nordicwool-overshirt',
     (SELECT id FROM categories WHERE slug = 'fashion'),
     'Breathable merino-blend heavyweight overshirt tailored for year-round layering and clean smart-casual wear.',
     129.00, 54.00, 85, 'https://images.unsplash.com/photo-1591047139829-d91aecb6caea?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-FA-202', 'Veloce Full-Grain Leather Backpack', 'veloce-leather-backpack',
     (SELECT id FROM categories WHERE slug = 'fashion'),
     'Water-resistant full-grain leather commuter pack with padded 16-inch laptop sleeve and luggage pass-through.',
     189.00, 88.00, 38, 'https://images.unsplash.com/photo-1553062407-98eeb64c6a62?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-FA-203', 'StrideLite Knit Running Sneakers', 'stridelite-sneakers',
     (SELECT id FROM categories WHERE slug = 'fashion'),
     'Ultra-lightweight engineered knit upper with dual-density EVA midsole for all-day urban cushioning.',
     139.00, 62.00, 92, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-HL-301', 'HaloBar Monitor Light & Desk Lamp', 'halobar-desk-lamp',
     (SELECT id FROM categories WHERE slug = 'home-living'),
     'Asymmetric glare-free optical desk lamp with wireless rotary dimmer and stepless 2700K-6500K color control.',
     89.00, 39.00, 110, 'https://images.unsplash.com/photo-1507473885765-e6ed057f782c?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-HL-302', 'BrewCraft Precision Pour-Over Kettle', 'brewcraft-kettle',
     (SELECT id FROM categories WHERE slug = 'home-living'),
     'Matte-black gooseneck electric kettle with PID temperature hold, brew stopwatch, and stainless steel interior.',
     99.00, 46.00, 54, 'https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-HL-303', 'ErgoRise Dual-Motor Standing Desk Mat & Stand', 'ergorise-laptop-stand',
     (SELECT id FROM categories WHERE slug = 'home-living'),
     'Anodized aluminum foldable riser and anti-fatigue comfort mat engineered for ergonomic home workspaces.',
     74.00, 31.00, 130, 'https://images.unsplash.com/photo-1593642632559-0c6d3fc62b89?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-FG-401', 'ChronoFit AMOLED GPS Smartwatch', 'chronofit-gps-watch',
     (SELECT id FROM categories WHERE slug = 'fitness-gear'),
     'Dual-band GPS tracking, continuous HRV & SpO2 monitoring, 14-day battery, and 5ATM swim resistance.',
     229.00, 118.00, 44, 'https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-FG-402', 'ThermoCore Insulated Flask 1L', 'thermocore-flask',
     (SELECT id FROM categories WHERE slug = 'fitness-gear'),
     'Triple-wall copper-lined stainless flask keeping drinks ice-cold for 36 hours or piping hot for 18 hours.',
     39.00, 14.00, 180, 'https://images.unsplash.com/photo-1602143407151-7111542de6e8?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-FG-403', 'DeepRelief Percussive Massage Gun', 'deeprelief-massage-gun',
     (SELECT id FROM categories WHERE slug = 'fitness-gear'),
     'Quiet brushless 5-speed percussive muscle massager with 6 interchangeable recovery heads and carry case.',
     149.00, 68.00, 40, 'https://images.unsplash.com/photo-1576678927484-cc907957088c?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-AC-501', 'VoltDock 100W GaN 4-Port Charger', 'voltdock-gan-charger',
     (SELECT id FROM categories WHERE slug = 'accessories'),
     'Compact Gallium Nitride fast charger with 3x USB-C PD 3.0 and 1x USB-A for laptops, tablets, and phones.',
     69.00, 29.00, 145, 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?auto=format&fit=crop&w=800&q=80', TRUE, TRUE),

    ('NC-AC-502', 'Nomad Tech Organizer Pouch', 'nomad-tech-pouch',
     (SELECT id FROM categories WHERE slug = 'accessories'),
     'Origami-style ballistic nylon organizer with elastic cable loops, SD card slots, and weatherproof YKK zipper.',
     45.00, 17.00, 160, 'https://images.unsplash.com/photo-1548036328-c9fa89d128fa?auto=format&fit=crop&w=800&q=80', FALSE, TRUE),

    ('NC-AC-503', 'HyperLink 8-in-1 Thunderbolt Hub', 'hyperlink-usb-hub',
     (SELECT id FROM categories WHERE slug = 'accessories'),
     '4K60 HDMI, 2.5GbE Ethernet, UHS-II SD/microSD, and 100W pass-through charging in a brushed aluminum shell.',
     79.00, 34.00, 95, 'https://images.unsplash.com/photo-1625842268584-8f3296236761?auto=format&fit=crop&w=800&q=80', FALSE, TRUE);

INSERT INTO coupons (code, discount_percent, min_order_amount, active, expires_at)
VALUES
    ('WELCOME10', 10, 50.00, TRUE, CURRENT_TIMESTAMP + INTERVAL '365' DAY),
    ('VIP20', 20, 250.00, TRUE, CURRENT_TIMESTAMP + INTERVAL '365' DAY),
    ('SAVE15', 15, 120.00, TRUE, CURRENT_TIMESTAMP + INTERVAL '180' DAY);

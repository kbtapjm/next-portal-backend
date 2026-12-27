ALTER TABLE portal_admin_menu ADD COLUMN portal VARCHAR(10) NOT NULL DEFAULT 'ADMIN';
ALTER TABLE portal_admin_menu ADD COLUMN screen_code VARCHAR(30);
UPDATE portal_admin_menu SET screen_code = code WHERE parent_code IS NOT NULL;
INSERT INTO portal_admin_menu (code, label, portal, screen_code, parent_code, display_order, visible) VALUES
    ('user_catalog', '데이터 카탈로그', 'USER', 'catalog', NULL, 1, TRUE),
    ('user_mine', '내 데이터셋', 'USER', 'mine', NULL, 2, TRUE),
    ('user_favorites', '관심 데이터', 'USER', 'favorites', NULL, 3, TRUE),
    ('user_account', '내 정보', 'USER', 'account', NULL, 4, TRUE);
UPDATE portal_permission SET description = '관리자·사용자 포탈 메뉴 구성 및 노출 설정 변경' WHERE code = 'menu:manage';

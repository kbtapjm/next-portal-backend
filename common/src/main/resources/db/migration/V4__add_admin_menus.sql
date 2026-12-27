CREATE TABLE portal_admin_menu (
    code VARCHAR(30) PRIMARY KEY,
    label VARCHAR(40) NOT NULL,
    parent_code VARCHAR(30),
    display_order INTEGER NOT NULL,
    visible BOOLEAN NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_admin_menu_parent FOREIGN KEY (parent_code) REFERENCES portal_admin_menu (code)
);

INSERT INTO portal_admin_menu (code, label, parent_code, display_order, visible) VALUES
    ('data', '데이터 관리', NULL, 1, TRUE),
    ('users', '사용자 관리', NULL, 2, TRUE);
INSERT INTO portal_admin_menu (code, label, parent_code, display_order, visible) VALUES
    ('datasets', '데이터셋 관리', 'data', 1, TRUE),
    ('categories', '카테고리 관리', 'data', 2, TRUE),
    ('members', '사용자', 'users', 1, TRUE),
    ('roles', '역할·권한 관리', 'users', 2, TRUE);

INSERT INTO portal_permission (code, description) VALUES ('menu:manage', '관리자 메뉴 구성 및 노출 설정 변경');
INSERT INTO portal_role_permission (role_code, permission_code) VALUES ('ADMIN', 'menu:manage');
UPDATE portal_role SET permission_revision = permission_revision + 1, version = version + 1 WHERE code = 'ADMIN';

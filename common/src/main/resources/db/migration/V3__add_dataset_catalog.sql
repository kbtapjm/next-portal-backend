CREATE TABLE portal_dataset (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    provider VARCHAR(200) NOT NULL,
    source_url VARCHAR(2000) NOT NULL,
    category VARCHAR(100) NOT NULL,
    update_frequency VARCHAR(200) NOT NULL,
    reference_date DATE,
    terms VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_dataset_owner FOREIGN KEY (owner_id) REFERENCES portal_member (id),
    CONSTRAINT ck_dataset_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED'))
);
CREATE INDEX ix_dataset_catalog ON portal_dataset (status, updated_at, id);
CREATE INDEX ix_dataset_owner ON portal_dataset (owner_id, updated_at, id);
CREATE INDEX ix_dataset_category ON portal_dataset (category, status);

CREATE TABLE portal_dataset_column (
    dataset_id BIGINT NOT NULL,
    column_order INTEGER NOT NULL,
    column_name VARCHAR(100) NOT NULL,
    data_type VARCHAR(80) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    unit VARCHAR(100) NOT NULL,
    required_value BOOLEAN NOT NULL,
    PRIMARY KEY (dataset_id, column_order),
    CONSTRAINT fk_dataset_column FOREIGN KEY (dataset_id) REFERENCES portal_dataset (id) ON DELETE CASCADE
);
CREATE TABLE portal_dataset_tag (
    dataset_id BIGINT NOT NULL,
    tag VARCHAR(50) NOT NULL,
    PRIMARY KEY (dataset_id, tag),
    CONSTRAINT fk_dataset_tag FOREIGN KEY (dataset_id) REFERENCES portal_dataset (id) ON DELETE CASCADE
);
CREATE INDEX ix_dataset_tag_value ON portal_dataset_tag (tag, dataset_id);

CREATE TABLE portal_dataset_review (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    dataset_id BIGINT NOT NULL,
    actor_id BIGINT NOT NULL,
    action VARCHAR(30) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_dataset_review FOREIGN KEY (dataset_id) REFERENCES portal_dataset (id) ON DELETE CASCADE,
    CONSTRAINT fk_dataset_review_actor FOREIGN KEY (actor_id) REFERENCES portal_member (id)
);
CREATE INDEX ix_dataset_review_history ON portal_dataset_review (dataset_id, id);

INSERT INTO portal_permission (code, description) VALUES
    ('portal:access', '사용자 포털 로그인 및 접근'),
    ('dataset:read', '데이터 카탈로그 및 데이터셋 상세 조회'),
    ('dataset:submit', '본인 데이터셋 등록·수정·재신청'),
    ('dataset:manage', '관리자 데이터셋 등록·수정·공개 관리'),
    ('dataset:review', '데이터셋 승인·반려');
INSERT INTO portal_role_permission (role_code, permission_code)
    SELECT 'ADMIN', code FROM portal_permission WHERE code IN
        ('portal:access', 'dataset:read', 'dataset:submit', 'dataset:manage', 'dataset:review');
INSERT INTO portal_role_permission (role_code, permission_code) VALUES
    ('USER', 'portal:access'), ('USER', 'dataset:read'), ('USER', 'dataset:submit');
-- Changed grants revoke existing sessions through the established authorization fingerprint.
UPDATE portal_role SET permission_revision = permission_revision + 1, version = version + 1
    WHERE code IN ('ADMIN', 'USER');

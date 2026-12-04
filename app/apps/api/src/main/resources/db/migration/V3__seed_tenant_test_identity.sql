INSERT INTO organizations (id, name, slug)
VALUES ('00000000-0000-0000-0000-000000000002', 'Organization B', 'organization-b')
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, email, display_name)
VALUES (
    '00000000-0000-0000-0000-000000000002',
    'viewer@forgeops.local',
    'Viewer User'
)
ON CONFLICT (id) DO NOTHING;

INSERT INTO memberships (user_id, organization_id, role)
VALUES (
    '00000000-0000-0000-0000-000000000002',
    '00000000-0000-0000-0000-000000000002',
    'VIEWER'
)
ON CONFLICT (user_id, organization_id) DO UPDATE SET role = 'VIEWER';

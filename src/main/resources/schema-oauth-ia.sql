-- Tabelas do servidor de autorização das IAs, a partir do esquema oficial do Spring Security 7.2, rodado a cada
-- subida. Vale em PostgreSQL e em H2. Mudanças sobre o oficial: blob por text e timestamp com fuso (nota dele);
-- os valores buscados em varchar, para terem índice (deles só entra o SHA-256: ver AutorizacoesIa); criada_em e a última tabela, que são nossas.
create table if not exists oauth2_registered_client (
    id varchar(100) not null primary key,
    client_id varchar(100) not null unique,
    client_id_issued_at timestamp with time zone default current_timestamp not null,
    client_secret varchar(200),
    client_secret_expires_at timestamp with time zone,
    client_name varchar(200) not null,
    client_authentication_methods varchar(1000) not null,
    authorization_grant_types varchar(1000) not null,
    redirect_uris varchar(1000),
    post_logout_redirect_uris varchar(1000),
    scopes varchar(1000) not null,
    client_settings varchar(2000) not null,
    token_settings varchar(2000) not null
);

create table if not exists oauth2_authorization (
    id varchar(100) not null primary key,
    registered_client_id varchar(100) not null,
    principal_name varchar(255) not null,
    authorization_grant_type varchar(100) not null,
    authorized_scopes varchar(1000),
    attributes text,
    state varchar(500),
    authorization_code_value varchar(500),
    authorization_code_issued_at timestamp with time zone,
    authorization_code_expires_at timestamp with time zone,
    authorization_code_metadata text,
    access_token_value varchar(500),
    access_token_issued_at timestamp with time zone,
    access_token_expires_at timestamp with time zone,
    access_token_metadata text,
    access_token_type varchar(100),
    access_token_scopes varchar(1000),
    oidc_id_token_value text,
    oidc_id_token_issued_at timestamp with time zone,
    oidc_id_token_expires_at timestamp with time zone,
    oidc_id_token_metadata text,
    refresh_token_value varchar(500),
    refresh_token_issued_at timestamp with time zone,
    refresh_token_expires_at timestamp with time zone,
    refresh_token_metadata text,
    user_code_value varchar(500),
    user_code_issued_at timestamp with time zone,
    user_code_expires_at timestamp with time zone,
    user_code_metadata text,
    device_code_value varchar(500),
    device_code_issued_at timestamp with time zone,
    device_code_expires_at timestamp with time zone,
    device_code_metadata text,
    criada_em timestamp with time zone default current_timestamp not null
);
create index if not exists idx_oauth2_auth_state on oauth2_authorization (state);
create index if not exists idx_oauth2_auth_code on oauth2_authorization (authorization_code_value);
create index if not exists idx_oauth2_auth_access on oauth2_authorization (access_token_value);
create index if not exists idx_oauth2_auth_refresh on oauth2_authorization (refresh_token_value);

-- Renovações já trocadas, só o SHA-256: reapresentar uma delas denuncia que o token vazou.
create table if not exists oauth2_renovacao_trocada (
    resumo varchar(100) not null primary key,
    autorizacao_id varchar(100) not null references oauth2_authorization (id) on delete cascade,
    trocada_em timestamp with time zone not null
);
create index if not exists idx_oauth2_renovacao_autorizacao on oauth2_renovacao_trocada (autorizacao_id);

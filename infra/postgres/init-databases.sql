CREATE ROLE catalogue_user LOGIN PASSWORD 'catalogue_password';
CREATE DATABASE catalogue OWNER catalogue_user;

CREATE ROLE media_user LOGIN PASSWORD 'media_password';
CREATE DATABASE media OWNER media_user;
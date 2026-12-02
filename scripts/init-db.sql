-- Script reproductible d'initialisation PostgreSQL pour le TP
-- A exécuter avec un compte d'administration PostgreSQL (ex: postgres)
-- Remplacez <mot_de_passe_local_a_definir> avant exécution (ne jamais commiter de vrai mot de passe).

-- 1. Création du rôle applicatif restreint (non superutilisateur, sans CREATEDB ni CREATEROLE)
CREATE ROLE tp_api WITH
    LOGIN
    PASSWORD '<mot_de_passe_local_a_definir>'
    NOSUPERUSER
    NOCREATEDB
    NOCREATEROLE
    NOINHERIT;

-- 2. Création de la base principale du TP dont tp_api est propriétaire
CREATE DATABASE tp_rest
    OWNER tp_api
    ENCODING 'UTF8';

-- 3. Création d'une base séparée pour les tests d'intégration PostgreSQL
CREATE DATABASE tp_rest_test
    OWNER tp_api
    ENCODING 'UTF8';

-- 4. Droits sur le schéma public de la base tp_rest
\connect tp_rest
ALTER SCHEMA public OWNER TO tp_api;
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;

-- 5. Droits sur le schéma public de la base tp_rest_test
\connect tp_rest_test
ALTER SCHEMA public OWNER TO tp_api;
GRANT USAGE, CREATE ON SCHEMA public TO tp_api;

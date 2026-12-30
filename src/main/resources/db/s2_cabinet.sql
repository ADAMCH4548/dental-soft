USE dentalProAuthDB;

CREATE TABLE IF NOT EXISTS clinic_info (
    id      INT NOT NULL,
    name    VARCHAR(100) NOT NULL,
    address VARCHAR(200) NOT NULL,
    phone   VARCHAR(30) NOT NULL,
    CONSTRAINT pk_clinic_info PRIMARY KEY (id)
);

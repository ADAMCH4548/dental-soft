package ma.dentalPro.domain.account;

import ma.dentalPro.domain.enums.RoleType;

/** speciality and orderNumber are only used for a doctor. */
public record NewAccount(String nom, String prenom, String email, String login, String password,
                         RoleType role, String speciality, String orderNumber) {}

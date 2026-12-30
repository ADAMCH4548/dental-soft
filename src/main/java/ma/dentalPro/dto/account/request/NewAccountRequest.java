package ma.dentalPro.dto.account.request;

import ma.dentalPro.domain.enums.RoleType;

/** speciality and orderNumber are only used for a doctor. */
public record NewAccountRequest(String nom, String prenom, String email, String login, String password,
                                RoleType role, String speciality, String orderNumber) {}

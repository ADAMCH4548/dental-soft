package ma.dentalPro.domain.account;

import ma.dentalPro.domain.enums.RoleType;

public record Account(Long id, String nom, String prenom, String login, String email,
                      RoleType role, boolean active) {}

package ma.dentalPro.dto.account.response;

import ma.dentalPro.domain.enums.RoleType;

public record AccountDto(Long id, String nom, String prenom, String login, String email,
                      RoleType role, boolean active) {}

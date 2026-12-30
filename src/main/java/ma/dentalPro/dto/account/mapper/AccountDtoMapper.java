package ma.dentalPro.dto.account.mapper;

import ma.dentalPro.domain.account.Account;
import ma.dentalPro.dto.account.response.AccountDto;
import java.util.List;

/** Converts account objects to DTOs. Static and stateless. */
public final class AccountDtoMapper {

    private AccountDtoMapper() {}

    public static AccountDto toDto(Account a) {
        return new AccountDto(a.id(), a.nom(), a.prenom(), a.login(), a.email(), a.role(), a.active());
    }

    public static List<AccountDto> toDtos(List<Account> items) {
        return items.stream().map(AccountDtoMapper::toDto).toList();
    }
}

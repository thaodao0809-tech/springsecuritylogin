package vn.edu.hcmute.uteshop;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AccountMapper {
    @Mapping(target = "roleName", source = "role.name")
    AccountView toView(Account account);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "pendingRegistration", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "role", ignore = true)
    Account toEntity(Identity input);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "pendingRegistration", ignore = true)
    @Mapping(target = "enabled", ignore = true)
    @Mapping(target = "role", ignore = true)
    void apply(Identity input, @MappingTarget Account account);
}

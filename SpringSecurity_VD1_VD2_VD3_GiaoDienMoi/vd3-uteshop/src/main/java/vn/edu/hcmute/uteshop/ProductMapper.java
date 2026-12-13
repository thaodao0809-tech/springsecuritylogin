package vn.edu.hcmute.uteshop;

import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ProductMapper {
    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "ownerName", source = "owner.fullName")
    ProductView toView(Product product);

    @Mapping(target = "ownerId", source = "owner.id")
    @Mapping(target = "removeImage", ignore = true)
    ProductForm toForm(Product product);

    @Mapping(target = "owner", ignore = true)
    Product toEntity(ProductForm input);

    @Mapping(target = "owner", ignore = true)
    void apply(ProductForm input, @MappingTarget Product product);
}

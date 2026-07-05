package sn.samaouvrier.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import sn.samaouvrier.dto.response.RequestResponse;
import sn.samaouvrier.entity.Request;

@Mapper
public interface RequestMapper {

    @Mapping(target = "clientId",  source = "client.id")
    @Mapping(target = "clientNom", source = "client.nom")
    @Mapping(target = "photos",    expression = "java(request.getPhotos().stream().map(p -> p.getPhotoUrl()).toList())")
    RequestResponse toResponse(Request request);
}

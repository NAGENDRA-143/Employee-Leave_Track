package org.example.axiotechxleavehub.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProfileUploadResponseDTO {

    private String folder;

    private String profileType;

    private String entityId;

    private String objectKey;

    private String fileName;

    private String contentType;

    private Long sizeBytes;

    private String objectUrl;
}
# File & Image Upload Service

This guide explains how to implement file and image uploads in your application. It covers the REST controller implementation and how to integrate with the underlying cloud storage service.

## Overview

The file upload feature is built around the `CloudStorage` service, which abstracts the specific cloud provider (AWS S3, Google Cloud Storage). The implementation typically involves:

1.  A **Controller** to handle `multipart/form-data` requests.
2.  A **Service** to validate business logic and delegate storage operations to `CloudStorage`.

## Controller Implementation

The following `ImageUploadController` demonstrates how to expose an endpoint for uploading multiple images. It uses `MultipartFile` to handle file data and Swagger annotations for documentation.

```java
package com.sample.reform.usecase.imageupload.controller;

import com.sixsprints.core.exception.EntityInvalidException;
import com.sixsprints.core.utils.RestResponse;
import com.sixsprints.core.utils.RestUtil;
import com.sample.reform.usecase.imageupload.dto.ImageUploadResponseDto;
import com.sample.reform.usecase.imageupload.service.ImageUploadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST controller for uploading images to AWS S3 storage.
 * This endpoint is publicly accessible without authentication.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
@Tag(name = "Image Upload", description = "APIs for uploading images to cloud storage")
public class ImageUploadController {

    private final ImageUploadService imageUploadService;

    /**
     * Uploads one or multiple image files to AWS S3 storage.
     * This endpoint is publicly accessible to both authenticated and guest users.
     *
     * @param files List of image files to upload (JPEG, JPG, PNG, GIF, BMP, WEBP)
     * @return RestResponse containing list of uploaded image details with URLs
     * @throws EntityInvalidException if validation fails
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "Upload images to S3 storage",
        description = "Uploads one or multiple image files to AWS S3. Accepts JPEG, JPG, PNG, GIF, BMP, and WEBP formats. Maximum file size is 10 MB per file. Maximum 10 files per request. This endpoint is publicly accessible without authentication."
    )
    public ResponseEntity<RestResponse<List<ImageUploadResponseDto>>> uploadImages(
            @Parameter(
                description = "Image files to upload (max 10 MB each, max 10 files, formats: JPEG, JPG, PNG, GIF, BMP, WEBP)",
                required = true
            )
            @RequestParam("files") List<MultipartFile> files) throws EntityInvalidException {
        
        log.info("Received request to upload {} image(s)", files.size());
        
        List<ImageUploadResponseDto> uploadedImages = imageUploadService.uploadImages(files);
        
        log.info("Successfully uploaded {} image(s)", uploadedImages.size());
        
        return RestUtil.successResponse(uploadedImages);
    }
}
```

## Service Layer Integration

The `ImageUploadService` is responsible for business logic such as file validation (size, format) and calling the storage service.

> [!IMPORTANT]
> The service layer **must** internally use the `com.sixsprints.cloudservice.service.CloudStorage` interface to perform the actual upload operations. This ensures decoupling from specific cloud providers.

For details on how to use the `CloudStorage` service, refer to the java-google-cloud-storage-and-aws-s3-service.

### Example Service Implementation

```java
@Service
@RequiredArgsConstructor
public class ImageUploadService {

    private final CloudStorage cloudStorage;
    private final String bucketName = "my-app-images"; // Or configured via properties

    public List<ImageUploadResponseDto> uploadImages(List<MultipartFile> files) {
        List<ImageUploadResponseDto> responses = new ArrayList<>();

        for (MultipartFile file : files) {
            // 1. Convert MultipartFile to FileDto
            FileDto fileDto = FileDto.builder()
                .fileName(file.getOriginalFilename())
                .bytes(file.getBytes())
                .build();

            // 2. Upload using CloudStorage
            String url = cloudStorage.upload(fileDto, bucketName);

            // 3. Collect response
            responses.add(new ImageUploadResponseDto(file.getOriginalFilename(), url));
        }

        return responses;
    }
}
```
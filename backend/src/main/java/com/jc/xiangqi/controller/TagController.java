package com.jc.xiangqi.controller;

import com.jc.xiangqi.dto.ApiResponse;
import com.jc.xiangqi.dto.TagRequest;
import com.jc.xiangqi.entity.Tag;
import com.jc.xiangqi.security.JwtUserDetails;
import com.jc.xiangqi.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Tag>>> listTags(
            @AuthenticationPrincipal JwtUserDetails userDetails) {
        try {
            List<Tag> tags = tagService.getTagsByUserId(userDetails.getUserId());
            return ResponseEntity.ok(ApiResponse.success(tags));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Tag>> getTag(@PathVariable Long id) {
        try {
            Tag tag = tagService.getTagById(id);
            return ResponseEntity.ok(ApiResponse.success(tag));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Tag>> createTag(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @Valid @RequestBody TagRequest request) {
        try {
            Tag tag = tagService.createTag(userDetails.getUserId(), request);
            return ResponseEntity.ok(ApiResponse.success("Tag created successfully", tag));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Tag>> updateTag(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long id,
            @Valid @RequestBody TagRequest request) {
        try {
            Tag tag = tagService.updateTag(id, userDetails.getUserId(), request);
            return ResponseEntity.ok(ApiResponse.success("Tag updated successfully", tag));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTag(
            @AuthenticationPrincipal JwtUserDetails userDetails,
            @PathVariable Long id) {
        try {
            tagService.deleteTag(id, userDetails.getUserId());
            return ResponseEntity.ok(ApiResponse.success("Tag deleted successfully", null));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }
}

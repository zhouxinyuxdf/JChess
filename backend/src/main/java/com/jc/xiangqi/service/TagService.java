package com.jc.xiangqi.service;

import com.jc.xiangqi.dto.TagRequest;
import com.jc.xiangqi.entity.Tag;
import com.jc.xiangqi.mapper.TagMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagMapper tagMapper;

    public List<Tag> getTagsByUserId(Long userId) {
        return tagMapper.findByUserId(userId);
    }

    public Tag getTagById(Long tagId) {
        Tag tag = tagMapper.findById(tagId);
        if (tag == null) {
            throw new RuntimeException("Tag not found");
        }
        return tag;
    }

    @Transactional
    public Tag createTag(Long userId, TagRequest request) {
        // Check if tag with same name exists
        Tag existingTag = tagMapper.findByUserIdAndName(userId, request.getName());
        if (existingTag != null) {
            throw new RuntimeException("Tag with this name already exists");
        }

        Tag tag = new Tag();
        tag.setUserId(userId);
        tag.setName(request.getName());
        tag.setColor(request.getColor() != null ? request.getColor() : "#409EFF");
        
        tagMapper.insert(tag);
        return tag;
    }

    @Transactional
    public Tag updateTag(Long tagId, Long userId, TagRequest request) {
        Tag tag = tagMapper.findById(tagId);
        
        if (tag == null) {
            throw new RuntimeException("Tag not found");
        }
        
        if (!tag.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        // Check if new name conflicts with existing tag
        if (!tag.getName().equals(request.getName())) {
            Tag existingTag = tagMapper.findByUserIdAndName(userId, request.getName());
            if (existingTag != null) {
                throw new RuntimeException("Tag with this name already exists");
            }
        }

        tag.setName(request.getName());
        if (request.getColor() != null) {
            tag.setColor(request.getColor());
        }
        
        tagMapper.update(tag);
        return tagMapper.findById(tagId);
    }

    @Transactional
    public void deleteTag(Long tagId, Long userId) {
        Tag tag = tagMapper.findById(tagId);
        
        if (tag == null) {
            throw new RuntimeException("Tag not found");
        }
        
        if (!tag.getUserId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }
        
        tagMapper.deleteById(tagId);
    }
}

package com.pulsedesk.controller;

import com.pulsedesk.dto.CommentResponse;
import com.pulsedesk.dto.CreateCommentRequest;
import com.pulsedesk.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/comments")
public class CommentController {

    private final CommentService service;

    public CommentController(CommentService service) {
        this.service = service;
    }

    /** Stores and analyzes a comment; responds 201 with the outcome, including any ticket created. */
    @PostMapping
    public ResponseEntity<CommentResponse> create(@Valid @RequestBody CreateCommentRequest request) {
        CommentResponse body = CommentResponse.from(service.submit(request.text(), request.source()));
        return ResponseEntity
                .created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").build(body.id()))
                .body(body);
    }

    @GetMapping
    public List<CommentResponse> list() {
        return service.findAll().stream().map(CommentResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CommentResponse get(@PathVariable Long id) {
        return CommentResponse.from(service.get(id));
    }
}

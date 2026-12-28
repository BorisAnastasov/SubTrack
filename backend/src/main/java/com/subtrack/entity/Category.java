package com.subtrack.entity;

import com.subtrack.constant.DbConstants;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = DbConstants.CATEGORY_NAME_MAX_LENGTH)
    @Column(nullable = false, length = DbConstants.CATEGORY_NAME_MAX_LENGTH)
    private String name;

    @Pattern(regexp = "^#(?:[0-9a-fA-F]{3}){1,2}$")
    @Size(max = DbConstants.COLOR_HEX_MAX_LENGTH)
    @Column(length = DbConstants.COLOR_HEX_MAX_LENGTH)
    private String color;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;
}
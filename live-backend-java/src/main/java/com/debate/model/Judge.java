package com.debate.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Judge {
    private String id;
    private String name;
    private String role;
    private String avatar;
    private int leftVotes;
    private int rightVotes;
}

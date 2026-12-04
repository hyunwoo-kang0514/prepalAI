package com.preppal.app.controller;

import com.preppal.app.dto.SearchForm;
import com.preppal.app.service.GroupService;
import com.preppal.studymate.model.StudyGroup;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/groups")
public class GroupController {

    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    /** POST /groups/{groupId}/join: join the given study group. */
    @PostMapping("/{groupId}/join")
    public StudyGroup joinStudyGroup(@PathVariable long groupId) {
        return groupService.joinStudyGroup(groupId);
    }


    /**
     * Find compatible groups based on user input
     * @param form user request form
     * @return compatible groups based on user information
     */
    @PostMapping("/find")
    public List<StudyGroup> findCompatibleGroups(@RequestBody SearchForm form) {
        return groupService.findCompatibleGroups(form);
    }
}


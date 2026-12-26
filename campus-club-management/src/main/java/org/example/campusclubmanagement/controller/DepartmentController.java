package org.example.campusclubmanagement.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.campusclubmanagement.common.Result;
import org.example.campusclubmanagement.dto.DepartmentCreateDTO;
import org.example.campusclubmanagement.dto.DepartmentUpdateDTO;
import org.example.campusclubmanagement.entity.Department;
import org.example.campusclubmanagement.service.DepartmentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 部门管理控制器
 */
@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    /**
     * 根据社团ID查询部门列表
     */
    @GetMapping("/club/{clubId}")
    public Result<List<Department>> listByClubId(@PathVariable Long clubId) {
        return Result.success(departmentService.listByClubId(clubId));
    }

    /**
     * 根据ID查询部门
     */
    @GetMapping("/{id:\\d+}")
    public Result<Department> getById(@PathVariable Long id) {
        return Result.success(departmentService.getById(id));
    }

    /**
     * 新增部门
     */
    @PostMapping
    public Result<Void> add(@Valid @RequestBody DepartmentCreateDTO department) {
        departmentService.add(department);
        return Result.success();
    }

    /**
     * 更新部门
     */
    @PutMapping
    public Result<Void> update(@Valid @RequestBody DepartmentUpdateDTO department) {
        departmentService.update(department);
        return Result.success();
    }

    /**
     * 删除部门
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return Result.success();
    }
}

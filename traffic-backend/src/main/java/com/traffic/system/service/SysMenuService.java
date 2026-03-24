package com.traffic.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.traffic.common.exception.BusinessException;
import com.traffic.system.dto.MenuUpsertRequest;
import com.traffic.system.entity.SysMenu;
import com.traffic.system.mapper.SysMenuMapper;
import com.traffic.system.vo.MenuTreeNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SysMenuService {

    private final SysMenuMapper sysMenuMapper;
    private final SysLogService sysLogService;

    public List<SysMenu> listAll() {
        return sysMenuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getSortOrder)
                .orderByAsc(SysMenu::getId));
    }

    public List<MenuTreeNode> tree() {
        return buildTree(listAll(), null);
    }

    public List<MenuTreeNode> menuTreeForPermissions(Set<String> permissions) {
        return buildTree(listAll(), permissions);
    }

    public SysMenu requireById(Long id) {
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException("菜单不存在");
        }
        return menu;
    }

    @Transactional
    public void create(MenuUpsertRequest request) {
        validateParent(request.getParentId());
        SysMenu menu = new SysMenu();
        BeanUtils.copyProperties(request, menu);
        sysMenuMapper.insert(menu);
        sysLogService.recordCurrent("新增菜单：" + request.getName());
    }

    @Transactional
    public void update(Long id, MenuUpsertRequest request) {
        SysMenu existing = requireById(id);
        if (request.getParentId() != null && request.getParentId().equals(id)) {
            throw new BusinessException("父级菜单不能是自身");
        }
        validateParent(request.getParentId());
        BeanUtils.copyProperties(request, existing);
        existing.setId(id);
        sysMenuMapper.updateById(existing);
        sysLogService.recordCurrent("更新菜单：" + request.getName());
    }

    @Transactional
    public void delete(Long id) {
        SysMenu existing = requireById(id);
        Long children = sysMenuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException("请先删除子菜单");
        }
        sysMenuMapper.deleteById(existing.getId());
        sysLogService.recordCurrent("删除菜单：" + existing.getName());
    }

    private void validateParent(Long parentId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        requireById(parentId);
    }

    private List<MenuTreeNode> buildTree(List<SysMenu> menus, Set<String> permissions) {
        List<MenuTreeNode> allNodes = menus.stream()
                .map(this::toNode)
                .sorted(Comparator.comparing(MenuTreeNode::getSortOrder).thenComparing(MenuTreeNode::getId))
                .toList();
        Map<Long, MenuTreeNode> nodeMap = allNodes.stream()
                .collect(Collectors.toMap(MenuTreeNode::getId, Function.identity()));
        List<MenuTreeNode> roots = new ArrayList<>();
        for (MenuTreeNode node : allNodes) {
            if (node.getVisible() != null && node.getVisible() == 0) {
                continue;
            }
            if (permissions != null && !permissions.isEmpty() && !allowed(node, permissions)) {
                continue;
            }
            if (node.getParentId() == null || node.getParentId() == 0L) {
                roots.add(node);
                continue;
            }
            MenuTreeNode parent = nodeMap.get(node.getParentId());
            if (parent != null) {
                parent.getChildren().add(node);
            }
        }
        if (permissions == null) {
            return roots;
        }
        return roots.stream().filter(this::hasAvailableNode).toList();
    }

    private boolean allowed(MenuTreeNode node, Set<String> permissions) {
        if (!StringUtils.hasText(node.getPermissionCode())) {
            return true;
        }
        return permissions.contains(node.getPermissionCode());
    }

    private boolean hasAvailableNode(MenuTreeNode node) {
        if (!node.getChildren().isEmpty()) {
            node.setChildren(node.getChildren().stream().filter(this::hasAvailableNode).toList());
            return !node.getChildren().isEmpty() || !StringUtils.hasText(node.getPermissionCode());
        }
        return true;
    }

    private MenuTreeNode toNode(SysMenu menu) {
        MenuTreeNode node = new MenuTreeNode();
        BeanUtils.copyProperties(menu, node);
        return node;
    }
}

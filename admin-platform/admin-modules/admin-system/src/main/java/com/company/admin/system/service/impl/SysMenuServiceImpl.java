package com.company.admin.system.service.impl;

import com.company.admin.common.constant.Constants;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.common.util.TreeUtils;
import com.company.admin.system.domain.SysMenu;
import com.company.admin.system.dto.request.SysMenuSaveReq;
import com.company.admin.system.mapper.SysMenuMapper;
import com.company.admin.system.service.SysMenuService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 菜单服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl implements SysMenuService {

    private final SysMenuMapper menuMapper;

    @Override
    public List<SysMenu> tree() {
        List<SysMenu> all = menuMapper.selectAllWithButtons();
        all.forEach(menu -> menu.setChildren(null));
        return TreeUtils.build(all,
                SysMenu::getMenuId,
                SysMenu::getParentId,
                SysMenu::getChildren,
                SysMenu::setChildren,
                0L);
    }

    @Override
    public List<SysMenu> list() {
        return menuMapper.selectAllWithButtons();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysMenuSaveReq req) {
        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        checkParent(parentId, null);
        if (menuMapper.countByParentAndName(parentId, req.getMenuName(), null) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "同级下已存在同名菜单");
        }

        SysMenu menu = new SysMenu();
        apply(menu, req);
        menu.setParentId(parentId);
        menuMapper.insert(menu);
        return menu.getMenuId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long menuId, SysMenuSaveReq req) {
        SysMenu exist = menuMapper.selectById(menuId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);

        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        if (Objects.equals(parentId, menuId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "上级菜单不能选择自己");
        }
        checkParent(parentId, menuId);
        if (menuMapper.countByParentAndName(parentId, req.getMenuName(), menuId) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "同级下已存在同名菜单");
        }

        SysMenu menu = new SysMenu();
        menu.setMenuId(menuId);
        apply(menu, req);
        menu.setParentId(parentId);
        menuMapper.updateById(menu);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long menuId) {
        SysMenu exist = menuMapper.selectById(menuId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);

        if (menuMapper.countChildren(menuId) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "存在子菜单，请先删除子级");
        }
        if (menuMapper.countRoleRef(menuId) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该菜单已分配给角色，请先在角色中取消勾选");
        }
        // sys_menu 没有 del_flag，直接物理删除
        menuMapper.deleteById(menuId);
    }

    // ==================== 私有方法 ====================

    private void apply(SysMenu menu, SysMenuSaveReq req) {
        menu.setMenuName(req.getMenuName());
        menu.setOrderNum(req.getOrderNum() == null ? 0 : req.getOrderNum());
        menu.setPath(req.getPath());
        menu.setComponent(req.getComponent());
        menu.setMenuType(req.getMenuType());
        menu.setVisible(req.getVisible() == null ? 0 : req.getVisible());
        menu.setStatus(req.getStatus() == null ? Constants.STATUS_NORMAL : req.getStatus());
        menu.setPerms(req.getPerms());
        menu.setIcon(req.getIcon());
    }

    /**
     * 父节点必须存在，且不能是自己或自己的子孙，否则树会成环。
     */
    private void checkParent(Long parentId, Long selfId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        SysMenu parent = menuMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "上级菜单不存在");
        }
        if (selfId == null) {
            return;
        }
        // 从候选父节点向上回溯，若能走回自己，说明选了自己的子孙
        List<Long> visited = new ArrayList<>();
        Long cursor = parentId;
        while (cursor != null && cursor != 0L && !visited.contains(cursor)) {
            if (Objects.equals(cursor, selfId)) {
                throw new BizException(ResultCode.PARAM_ERROR, "上级菜单不能选择自己的子菜单");
            }
            visited.add(cursor);
            SysMenu node = menuMapper.selectById(cursor);
            cursor = node == null ? null : node.getParentId();
        }
    }
}

package com.nextportal.common.menu.repository;

import com.nextportal.common.menu.entity.AdminMenu;
import com.nextportal.common.menu.entity.MenuPortal;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AdminMenuRepository extends JpaRepository<AdminMenu, String> {
    List<AdminMenu> findByPortalOrderByDisplayOrderAscCodeAsc(MenuPortal portal);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from AdminMenu m where m.portal = :portal order by m.code")
    List<AdminMenu> lockForUpdate(MenuPortal portal);
}

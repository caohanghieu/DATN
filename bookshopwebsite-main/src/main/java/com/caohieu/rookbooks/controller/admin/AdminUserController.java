package com.caohieu.rookbooks.controller.admin;

import com.caohieu.rookbooks.controller.common.BaseController;
import com.caohieu.rookbooks.entity.User;
import com.caohieu.rookbooks.service.OrderService;
import com.caohieu.rookbooks.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.Map;

@AllArgsConstructor
@Controller
@RequestMapping("admin/users_management")
public class AdminUserController extends BaseController {

    private UserService userService;
    private OrderService orderService;

    @GetMapping
    public String getUsersPage(@RequestParam(name = "page", defaultValue = "1") int page,
                               Model model) {
        int pageSize = 6;
        Pageable pageable = PageRequest.of(page - 1, pageSize);
        Page<User> usersPage = userService.getAllUserOrderByCreatedDate(pageable);
        
        Map<Long, Boolean> hasOrdersMap = new HashMap<>();
        for (User user : usersPage.getContent()) {
            hasOrdersMap.put(user.getId(), orderService.hasOrders(user));
        }

        model.addAttribute("users", usersPage);
        model.addAttribute("hasOrdersMap", hasOrdersMap);
        return "admin/user";
    }

    @GetMapping("/delete_user/{id}")
    public String deleteUser(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userService.deleteUserById(id);
        redirectAttributes.addFlashAttribute("successMessage", "Người dùng đã được xóa thành công.");
        return "redirect:/admin/users_management";
    }

    @org.springframework.web.bind.annotation.PostMapping("/update_role")
    public String updateUserRole(@RequestParam("userId") Long userId, @RequestParam("roleName") String roleName, RedirectAttributes redirectAttributes) {
        userService.updateUserRole(userId, roleName);
        redirectAttributes.addFlashAttribute("successMessage", "Cập nhật quyền thành công.");
        return "redirect:/admin/users_management";
    }
}

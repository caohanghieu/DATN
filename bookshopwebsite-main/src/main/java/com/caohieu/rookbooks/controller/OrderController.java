package com.caohieu.rookbooks.controller;

import com.caohieu.rookbooks.controller.common.BaseController;
import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.OrderDetail;
import com.caohieu.rookbooks.service.OrderDetailService;
import com.caohieu.rookbooks.service.OrderService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.List;

@AllArgsConstructor
@Controller
@RequestMapping("/orders")
public class OrderController extends BaseController {

    private OrderService orderService;
    private OrderDetailService orderDetailService;

    @GetMapping
    public String getOrders(Model model) {

        List<Order> orders = orderService.getAllOrdersByUser(getCurrentUser());
        model.addAttribute("orders", orders);
        return "user/orders_list";
    }

    @GetMapping("{id}")
    public String details(Model model, @PathVariable Long id) {

        Order order = orderService.getOrderById(id);
        List<OrderDetail> orderDetails = orderDetailService.getAllOrderDetailByOrder(order);
        model.addAttribute("order", order);

        model.addAttribute("ordersDetails", orderDetails);

        return "user/order_details";
    }

    @GetMapping("cancel/{id}")
    public String cancel(@PathVariable Long id) {

        Order order = orderService.getOrderById(id);
        orderService.cancelOrder(order);

        return "redirect:/orders/{id}";
    }

    @GetMapping("received/{id}")
    public String received(@PathVariable Long id) {

        Order order = orderService.getOrderById(id);
        orderService.setReceivedToOrder(order);

        return "redirect:/orders/{id}";
    }

    @GetMapping("export-excel/{id}")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long id) throws IOException {
        Order order = orderService.getOrderById(id);
        List<OrderDetail> orderDetails = orderDetailService.getAllOrderDetailByOrder(order);

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("HoaDon_" + (order.getCode() != null ? order.getCode() : order.getId()));

        // Create styles
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);
        headerStyle.setAlignment(HorizontalAlignment.CENTER);

        CellStyle currencyStyle = workbook.createCellStyle();
        DataFormat format = workbook.createDataFormat();
        currencyStyle.setDataFormat(format.getFormat("#,##0 ₫"));

        // Title
        Row titleRow = sheet.createRow(0);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("HOÁ ĐƠN MUA HÀNG");
        titleCell.setCellStyle(headerStyle);

        // Order Info
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm - dd/MM/yyyy");
        sheet.createRow(2).createCell(0).setCellValue("Mã đơn hàng: " + (order.getCode() != null ? order.getCode() : order.getId()));
        sheet.createRow(3).createCell(0).setCellValue("Người nhận: " + order.getReciever());
        sheet.createRow(4).createCell(0).setCellValue("Số điện thoại: " + order.getPhoneNumber());
        sheet.createRow(5).createCell(0).setCellValue("Địa chỉ: " + order.getShippingAddress());
        sheet.createRow(6).createCell(0).setCellValue("Ngày đặt: " + (order.getCreatedAt() != null ? sdf.format(order.getCreatedAt()) : ""));
        sheet.createRow(7).createCell(0).setCellValue("Phương thức thanh toán: " + order.getPaymentMethod());

        // Table Header
        Row tableHeader = sheet.createRow(9);
        String[] columns = {"STT", "Tên sách", "Số lượng", "Đơn giá", "Thành tiền"};
        for (int i = 0; i < columns.length; i++) {
            Cell cell = tableHeader.createCell(i);
            cell.setCellValue(columns[i]);
            cell.setCellStyle(headerStyle);
        }

        // Table Data
        int rowNum = 10;
        int stt = 1;
        for (OrderDetail detail : orderDetails) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(stt++);
            row.createCell(1).setCellValue(detail.getBook().getTitle());
            row.createCell(2).setCellValue(detail.getQuantity());
            
            Cell priceCell = row.createCell(3);
            priceCell.setCellValue(detail.getPrice());
            priceCell.setCellStyle(currencyStyle);

            Cell totalCell = row.createCell(4);
            totalCell.setCellValue(detail.getPrice() * detail.getQuantity());
            totalCell.setCellStyle(currencyStyle);
        }

        // Total
        Row totalRow = sheet.createRow(rowNum + 1);
        Cell totalLabelCell = totalRow.createCell(3);
        totalLabelCell.setCellValue("Tổng cộng:");
        totalLabelCell.setCellStyle(headerStyle);

        Cell totalValueCell = totalRow.createCell(4);
        totalValueCell.setCellValue(order.getTotalPrice());
        totalValueCell.setCellStyle(currencyStyle);

        // Auto-size columns
        for (int i = 0; i < columns.length; i++) {
            sheet.autoSizeColumn(i);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        workbook.write(baos);
        workbook.close();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDispositionFormData("attachment", "HoaDon_" + (order.getCode() != null ? order.getCode() : order.getId()) + ".xlsx");

        return ResponseEntity.ok()
                .headers(headers)
                .body(baos.toByteArray());
    }
}

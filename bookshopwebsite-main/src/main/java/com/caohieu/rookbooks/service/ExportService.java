package com.caohieu.rookbooks.service;

import com.caohieu.rookbooks.dto.BookDto;
import com.caohieu.rookbooks.dto.CategoryDto;
import com.caohieu.rookbooks.dto.OrderDTO;
import com.caohieu.rookbooks.entity.User;

import java.util.List;

public interface ExportService {

    String exportOrderReport(User user, List<OrderDTO> orderDTOList, String keyword);

    String exportCategoryReport(User user, List<CategoryDto> categoryDTOList, String keyword);

    String exportBookReport(User user, List<BookDto> bookDtoList, String keyword);

}

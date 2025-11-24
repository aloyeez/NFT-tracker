package com.example.nfttracker.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferFilterDTO {

    private String tokenId;
    private String address;
    private LocalDateTime startDate;
    private LocalDateTime endDate;
    private Integer page;
    private Integer size;
    private String sortBy;
    private String sortDirection;

    public int getPageNumber() {
        return page != null && page >= 0 ? page : 0;
    }

    public int getPageSize() {
        if (size == null || size <= 0) {
            return 20;
        }
        return Math.min(size, 100); // Max 100 items per page
    }

    public String getSortField() {
        if (sortBy == null || sortBy.isBlank()) {
            return "blockTimestamp";
        }
        return sortBy;
    }

    public String getSortOrder() {
        if (sortDirection != null && sortDirection.equalsIgnoreCase("asc")) {
            return "asc";
        }
        return "desc";
    }
}

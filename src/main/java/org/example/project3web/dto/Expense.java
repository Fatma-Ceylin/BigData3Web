package org.example.project3web.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class Expense {

    //controllerda user_idye göre filtrelendiği için empno yok burada
    private String dateTime;
    private String description;
    private String type;
    private int count;
    private double payment;
    private double total;


}

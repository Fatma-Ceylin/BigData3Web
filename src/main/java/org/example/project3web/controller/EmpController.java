package org.example.project3web.controller;

import org.example.project3web.model.Emp;
import org.example.project3web.dto.Expense;
import org.example.project3web.repository.EmpRepository;
import org.example.project3web.service.SparkIntegrationService;

import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.IOUtils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

@Controller
public class EmpController {

    @Autowired
    private EmpRepository empRepository; //depen. inj.

    @Autowired
    private SparkIntegrationService sparkService;

    //hdfsten fotolar
    private static final String HDFS_VIEW_URL =
            "http://127.0.0.1:9870/webhdfs/v1/user/hadoop/images/";

    private static final String HDFS_RPC =
            "hdfs://127.0.0.1:9000/";

    @GetMapping("/")
    public String index(Model model) {

        List<Emp> emps = empRepository.findAll();

        // HDFS image url set
        for (Emp e : emps) {
            if (e.getImgUrl() != null) {
                e.setImgUrl(HDFS_VIEW_URL + e.getImgUrl() + "?op=OPEN&user.name=hadoop");
            }

            // kişisel toplam harcama
            double total = sparkService.getTotalExpenseAuto(e.getEmpno());

            e.setTotalExpense(total);
        }

        // departman toplamları
        model.addAttribute("dept10", sparkService.getDeptTotal(10));
        model.addAttribute("dept20", sparkService.getDeptTotal(20));
        model.addAttribute("dept30", sparkService.getDeptTotal(30));
        model.addAttribute("dept40", sparkService.getDeptTotal(40));

        // overall total yani full
        model.addAttribute("systemTotal", sparkService.calculateTotalExpense());

        model.addAttribute("emps", emps);

        return "index";
    }


    @GetMapping("/{id}")
    public String empDetail(@PathVariable int id, Model model) {

        Emp emp = empRepository.findById(id).orElse(null);
        if (emp == null) return "redirect:/";

        if (emp.getImgUrl() != null) {
            emp.setImgUrl(HDFS_VIEW_URL + emp.getImgUrl() + "?op=OPEN&user.name=hadoop");
        }

        List<Expense> expenses = sparkService.getExpensesByEmpAllTables(id);
        double total = sparkService.getTotalExpenseByEmpAllTables(id);

        model.addAttribute("emp", emp);
        model.addAttribute("expenses", expenses);
        model.addAttribute("total", total);

        return "emp";
    }



    @GetMapping("/add")
    public String addForm(Model model) {
        model.addAttribute("emp", new Emp());
        return "add";
    }

    @PostMapping("/add")
    public String addEmp(
            @ModelAttribute("emp") Emp emp,
            @RequestParam("img") MultipartFile file) {

        try {
            if (!file.isEmpty()) {

                String fname = emp.getEmpno() + ".jpg";

                Configuration conf = new Configuration();
                conf.set("fs.defaultFS", HDFS_RPC);

                FileSystem fs = FileSystem.get(conf);
                Path path = new Path("/user/hadoop/images/" + fname);

                try (FSDataOutputStream out = fs.create(path, true);
                     InputStream in = file.getInputStream()) {
                    IOUtils.copyBytes(in, out, conf);
                }

                emp.setImgUrl(fname);
            }

            empRepository.save(emp);

        } catch (Exception e) {
            System.err.println("HDFS error: " + e.getMessage());
        }

        return "redirect:/";
    }
}

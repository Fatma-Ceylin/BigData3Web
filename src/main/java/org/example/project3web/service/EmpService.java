package org.example.project3web.service;

import org.example.project3web.model.Emp;
import org.example.project3web.repository.EmpRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmpService {

    private final EmpRepository empRepository;

    public EmpService(EmpRepository empRepository) {
        this.empRepository = empRepository;
    }



    public List<Emp> getAllEmps() {
        System.out.println("Fetching all employees from DB...");
        return empRepository.findAll();
    }


    public Emp getEmpById(Integer id) {
        System.out.println("Fetching employee " + id + " from DB...");
        return empRepository.findById(id).orElse(null);
    }



    public Emp addEmp(Emp emp) {
        System.out.println("Adding employee " + emp.getEmpno() + " to DB...");
        return empRepository.save(emp);
    }



    public void deleteEmpById(Integer id) {
        empRepository.deleteById(id);
    }

}

package com.example.demo.yuna;

import com.example.demo.yuna.entity.Yuna;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface DemoRepository {

    int insertYuna(Yuna yuna);

    List<Yuna> findAll();

    boolean existsByYuna(int yuna);

    int updateYuna(Yuna yuna);

    Yuna getByYuna(int yuna);

    void deleteByYuna(int yuna);
}

package com.codeit.hrbank.repository;

import com.codeit.hrbank.dto.response.DepartmentDto;
import com.codeit.hrbank.entity.Department;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    /*
     * 부서 목록 커서 페이지네이션
     * - keyword가 null이면 검색 조건을 적용하지 않는다.
     * - cursor가 null이면 첫 페이지다. cursor와 idAfter는 서비스에서 함께 있거나 함께 없도록 검증한다.
     * - 커서 조건은 (정렬 컬럼, id) 복합 비교를 OR로 풀어 쓴다. JPQL은 튜플 비교를 지원하지 않는다.
     * - employeeCount는 상관 서브쿼리로 한 번에 가져온다. (부서마다 COUNT 하면 N+1)
     * - limit에는 hasNext 판단을 위해 size + 1을 넘긴다.
     */

    @Query("""
            select new com.codeit.hrbank.dto.response.DepartmentDto(
                d.id, d.name, d.description, d.establishedDate,
                (select count(e) from Employee e where e.department = d))
            from Department d
            where (:keyword is null
                   or d.name like concat('%', :keyword, '%')
                   or d.description like concat('%', :keyword, '%'))
              and (:cursor is null
                   or d.establishedDate > :cursor
                   or (d.establishedDate = :cursor and d.id > :idAfter))
            order by d.establishedDate asc, d.id asc
            """)
    List<DepartmentDto> searchOrderByEstablishedDateAsc(@Param("keyword") String keyword,
                                                       @Param("cursor") LocalDate cursor,
                                                       @Param("idAfter") Long idAfter,
                                                       Limit limit);

    @Query("""
            select new com.codeit.hrbank.dto.response.DepartmentDto(
                d.id, d.name, d.description, d.establishedDate,
                (select count(e) from Employee e where e.department = d))
            from Department d
            where (:keyword is null
                   or d.name like concat('%', :keyword, '%')
                   or d.description like concat('%', :keyword, '%'))
              and (:cursor is null
                   or d.establishedDate < :cursor
                   or (d.establishedDate = :cursor and d.id < :idAfter))
            order by d.establishedDate desc, d.id desc
            """)
    List<DepartmentDto> searchOrderByEstablishedDateDesc(@Param("keyword") String keyword,
                                                        @Param("cursor") LocalDate cursor,
                                                        @Param("idAfter") Long idAfter,
                                                        Limit limit);

    @Query("""
            select new com.codeit.hrbank.dto.response.DepartmentDto(
                d.id, d.name, d.description, d.establishedDate,
                (select count(e) from Employee e where e.department = d))
            from Department d
            where (:keyword is null
                   or d.name like concat('%', :keyword, '%')
                   or d.description like concat('%', :keyword, '%'))
              and (:cursor is null
                   or d.name > :cursor
                   or (d.name = :cursor and d.id > :idAfter))
            order by d.name asc, d.id asc
            """)
    List<DepartmentDto> searchOrderByNameAsc(@Param("keyword") String keyword,
                                            @Param("cursor") String cursor,
                                            @Param("idAfter") Long idAfter,
                                            Limit limit);

    @Query("""
            select new com.codeit.hrbank.dto.response.DepartmentDto(
                d.id, d.name, d.description, d.establishedDate,
                (select count(e) from Employee e where e.department = d))
            from Department d
            where (:keyword is null
                   or d.name like concat('%', :keyword, '%')
                   or d.description like concat('%', :keyword, '%'))
              and (:cursor is null
                   or d.name < :cursor
                   or (d.name = :cursor and d.id < :idAfter))
            order by d.name desc, d.id desc
            """)
    List<DepartmentDto> searchOrderByNameDesc(@Param("keyword") String keyword,
                                             @Param("cursor") String cursor,
                                             @Param("idAfter") Long idAfter,
                                             Limit limit);

    @Query("""
            select count(d)
            from Department d
            where (:keyword is null
                   or d.name like concat('%', :keyword, '%')
                   or d.description like concat('%', :keyword, '%'))
            """)
    long countByKeyword(@Param("keyword") String keyword);
}

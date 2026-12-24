package com.cntt.rentalmanagement.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;

public class BaseRepository {
    private BaseRepository() {
    }

    @SuppressWarnings("unchecked")
    public static <T> List<T> getResultListNativeQuery(EntityManager em, String strQuery, Map<String, Object> params, Class<T> clazz) {
        Query query = em.createNativeQuery(strQuery, clazz);
        params.forEach(query::setParameter);
        return query.getResultList();
    }

    @SuppressWarnings("unchecked")
    public static <T> Page<T> getPagedNativeQuery(EntityManager em, String strQuery, String strCountQuery, Map<String, Object> params, Pageable pageable, Class<T> clazz) {
        Query count = em.createNativeQuery(strCountQuery);
        params.forEach(count::setParameter);
        Query query = em.createNativeQuery(strQuery, clazz);
        params.forEach(query::setParameter);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());
        return new PageImpl<>(query.getResultList(), pageable, ((Number) count.getSingleResult()).longValue());
    }
}

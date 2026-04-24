package org.kreyzon.stripe.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.Embeddable;

@Getter
@Setter
@Embeddable
public class WorkExpirence {
    private String name;
    private String position;
    private String toYear;
    private String fromYear;
    private String country;
}
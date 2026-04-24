package org.kreyzon.stripe.entity;

import lombok.Getter;
import lombok.Setter;

import javax.persistence.Entity;
import javax.persistence.Id;

@Entity
@Getter
@Setter
public class TranscriptCounter {
    @Id
    private Long id = 1L;

    private int lastUsedNumber;


}

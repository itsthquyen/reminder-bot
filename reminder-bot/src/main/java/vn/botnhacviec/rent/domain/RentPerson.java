package vn.botnhacviec.rent.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import vn.botnhacviec.common.repository.EncryptedTextConverter;

/** Người ở cùng, không kể mình. */
@Entity
@Table(name = "rent_person")
public class RentPerson {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Convert(converter = EncryptedTextConverter.class)
    @Column(name = "name_enc", nullable = false, length = 400)
    private String name;

    protected RentPerson() {
    }

    public RentPerson(Long roomId, String name) {
        this.roomId = roomId;
        this.name = name;
    }

    public Long getId() { return id; }

    public Long getRoomId() { return roomId; }

    public String getName() { return name; }

    public void setName(String name) { this.name = name; }
}

package ru.mirea.chessclub.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name="tournaments")
public class TournamentEntity{
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="public_id", nullable = false, unique = true)
    private UUID publicId;
    @Column(nullable = false, length=150)
    private String title;
    @Enumerated(EnumType.STRING)
    @Column(name="time_control", nullable=false, length=20)
    private TimeControl timeControl;
    @Column(name="start_date", nullable=false)
    private LocalDate startDate;
    @Column(name="end_date", nullable=false)
    private LocalDate endDate;
    @Column(name="max_participants", nullable=false)
    private Integer maxParticipants;
    @Column(name="min_rating")
    private Integer minRating;
    @Column(name="max_rating")
    private Integer maxRating;
    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=30)
    private TournamentStatus status;

    @Column(name="is_active", nullable=false)
    private boolean active;

    protected TournamentEntity(){

    }

    public TournamentEntity(
            String title,
            TimeControl timeControl,
            LocalDate startDate,
            LocalDate endDate,
            Integer maxParticipants,
            Integer minRating,
            Integer maxRating,
            TournamentStatus status
    ) {
        this.title = title;
        this.timeControl = timeControl;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxParticipants = maxParticipants;
        this.minRating = minRating;
        this.maxRating = maxRating;
        this.status = status;
        this.active = true;
    }

    public void updateDetails(
            String title,
            TimeControl timeControl,
            LocalDate startDate,
            LocalDate endDate,
            Integer maxParticipants,
            Integer minRating,
            Integer maxRating,
            TournamentStatus status
    ) {
        this.title = title;
        this.timeControl = timeControl;
        this.startDate = startDate;
        this.endDate = endDate;
        this.maxParticipants = maxParticipants;
        this.minRating = minRating;
        this.maxRating = maxRating;
        this.status = status;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @PrePersist
    private void beforeInsert(){
        if (publicId==null){
            publicId = UUID.randomUUID();
        }
    }
    public Long getId(){
        return id;
    }
    public UUID getPublicId(){
        return publicId;
    }
    public String getTitle(){
        return title;
    }
    public TimeControl getTimeControl(){
        return timeControl;
    }
    public LocalDate getStartDate(){
        return startDate;
    }
    public LocalDate getEndDate(){
        return endDate;
    }
    public Integer getMaxParticipants(){
        return maxParticipants;
    }
    public Integer getMinRating(){
        return minRating;
    }
    public Integer getMaxRating(){
        return maxRating;
    }
    public TournamentStatus getStatus(){
        return status;
    }
    public boolean isActive(){
        return active;
    }


}

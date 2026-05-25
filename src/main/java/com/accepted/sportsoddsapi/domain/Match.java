//package com.accepted.sportsoddsapi.domain;
//
//import com.fasterxml.jackson.annotation.JsonFormat;
//import com.fasterxml.jackson.annotation.JsonManagedReference;
//import jakarta.persistence.*;
//import lombok.*;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.util.List;
//
//@Entity
//@Table(name = "matches") // "match" is a reserved keyword in Postgres
//@Getter
//@Setter
//@Data
//@NoArgsConstructor
//@AllArgsConstructor
//@Builder
//public class Match {
//
//    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    private String description;
//
//    @Column(name = "match_date")
//    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd/MM/yyyy")
//    private LocalDate matchDate;
//
//    @Column(name = "match_time")
//    @JsonFormat(pattern = "HH:mm")
//    private LocalTime matchTime;
//
//    @Column(name = "team_a")
//    private String teamA;
//
//    @Column(name = "team_b")
//    private String teamB;
//
//    private Sport sport;
//
//    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
//    @JsonManagedReference
//    private List<MatchOdds> matchOdds;
//}

package com.accepted.sportsoddsapi.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(
        name = "matches",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "UK_match_teams_date",
                        columnNames = {"team_a", "team_b", "match_date"}
                )
        }
)
public class Match {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "match_date", nullable = false)
    @JsonFormat(pattern = "dd/MM/yyyy")
    private LocalDate matchDate;

    @Column(name = "match_time", nullable = false)
    @JsonFormat(pattern = "HH:mm")
    private LocalTime matchTime;

    @Column(name = "team_a", nullable = false)
    private String teamA;

    @Column(name = "team_b", nullable = false)
    private String teamB;

    @Column(name = "sport", nullable = false)
    private Sport sport;

    @OneToMany(mappedBy = "match", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<MatchOdds> matchOdds;
}
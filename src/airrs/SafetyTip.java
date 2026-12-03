package airrs;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SafetyTip {
    private final String tipId;
    private final String section;
    private final String situation;
    private final String title;
    private final String text;
    private final String myth;
    private final String fact;

    public SafetyTip(
        String tipId,
        String section,
        String situation,
        String title,
        String text,
        String myth,
        String fact
    ) {
        this.tipId = tipId;
        this.section = section;
        this.situation = situation;
        this.title = title;
        this.text = text;
        this.myth = myth;
        this.fact = fact;
    }

    public String getText() {
        return text;
    }

    public boolean matchesSection(String targetSection) {
        return section.equals(targetSection);
    }

    public Map<String, Object> toDTO() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tipId", tipId);
        m.put("section", section);
        if (situation != null) m.put("situation", situation);
        m.put("title", title);
        m.put("text", text);
        if (myth != null) m.put("myth", myth);
        if (fact != null) m.put("fact", fact);
        return m;
    }

    public static final List<SafetyTip> SAFETY_HUB_TIPS = List.of(
        new SafetyTip(
            "tip-commute-1",
            "tips",
            "Commuting",
            "Choosing Well-Lit Boarding Points",
            "When waiting for public transport after dusk, you have the option to wait near staffed campus gates, convenience stores, or well-lit waiting sheds where other commuters are present.",
            null,
            null
        ),
        new SafetyTip(
            "tip-campus-1",
            "tips",
            "Campus",
            "Walking Through Low-Visibility Walkways",
            "If a campus path has broken lighting or limited foot traffic, consider using main lit corridors, walking alongside classmates, or alerting campus security to the hazard.",
            null,
            null
        ),
        new SafetyTip(
            "tip-online-1",
            "tips",
            "Online",
            "Preserving Digital Harassment Records",
            "If someone sends unwanted messages or threats online, you may save screenshots showing timestamps and account URLs before muting or blocking the sender.",
            null,
            null
        ),
        new SafetyTip(
            "tip-followed-1",
            "tips",
            "Being Followed",
            "Moving Toward Public, Staffed Spaces",
            "If you suspect someone is following you, one option is to cross toward an open commercial establishment, campus guardhouse, or crowded area rather than heading directly to a quiet street.",
            null,
            null
        ),
        new SafetyTip(
            "after-1",
            "after-incident",
            null,
            "01. Prioritize Immediate Physical Safety",
            "Move to a place where you feel physically secure—a guard station, trusted friend’s space, barangay hall, or staffed establishment. Call 911 or campus security if immediate danger continues.",
            null,
            null
        ),
        new SafetyTip(
            "after-2",
            "after-incident",
            null,
            "02. Preserve Details at Your Own Pace",
            "When you feel ready, writing down time, location, clothing descriptions, or saving screenshots can help if you decide to submit an anonymous report or seek formal assistance later.",
            null,
            null
        ),
        new SafetyTip(
            "after-3",
            "after-incident",
            null,
            "03. Seek Confidential Support",
            "You do not have to process an experience alone. Campus GAD offices, barangay VAW desks, and trusted counselors can offer support without pressuring you into immediate legal action.",
            null,
            null
        ),
        new SafetyTip(
            "rights-1",
            "rights",
            null,
            "Republic Act No. 11313 — Safe Spaces Act (Public Spaces)",
            "Under RA 11313, gender-based sexual harassment in streets, public walkways, public transport, schools, and commercial spaces—including catcalling, wolf-whistling, unwanted sexual remarks, intrusive staring, stalking, and groping—is unlawful regardless of gender.",
            null,
            null
        ),
        new SafetyTip(
            "rights-2",
            "rights",
            null,
            "Schools & Educational Institutions Duty",
            "Educational institutions are mandated to establish anti-sexual harassment mechanisms, designate a Committee on Decorum and Investigation (CODI), maintain safe campus environments, and protect complainants from retaliation.",
            null,
            null
        ),
        new SafetyTip(
            "rights-3",
            "rights",
            null,
            "Online Gender-Based Harassment",
            "RA 11313 also penalizes online sexual harassment, non-consensual sharing of private media, cyberstalking, and repeated unwanted sexual advances across messaging and social platforms.",
            null,
            null
        ),
        new SafetyTip(
            "myth-1",
            "myths-facts",
            null,
            "Clothing and Timing",
            "Harassment is never caused by what a person wears or the time they walk outside.",
            "People invite harassment when they dress a certain way or walk out late at night.",
            "Harassment is solely the choice and responsibility of the perpetrator. Every person has the right to move safely in public spaces at any hour in any attire."
        ),
        new SafetyTip(
            "myth-2",
            "myths-facts",
            null,
            "Catcalling Is Not a Compliment",
            "Unwanted comments on appearance or whistling in public spaces constitute harassment under Philippine law.",
            "Catcalling and whistling are harmless compliments that victims should just ignore.",
            "Under RA 11313, catcalling and unwanted sexual remarks in public spaces are legally recognized as gender-based street harassment because they intimidate and demean targets."
        ),
        new SafetyTip(
            "myth-3",
            "myths-facts",
            null,
            "Delayed or Anonymous Reporting",
            "Waiting to speak up or choosing anonymity does not make an experience less real.",
            "If an incident was serious, the survivor would have immediately gone to the police.",
            "Fear of retaliation, stigma, or self-blame leads many survivors to wait months or stay silent. Anonymous reporting tools exist specifically to remove those barriers."
        )
    );

    public static final List<AirrsModels.HotlineContactDTO> HOTLINE_DIRECTORY = List.of(
        new AirrsModels.HotlineContactDTO(
            "hotline-911",
            "National Emergency Hotline",
            "911",
            "24/7 Emergency Dispatch",
            "Nationwide Immediate Danger",
            "For active threats, ongoing physical assault, or urgent medical and police response."
        ),
        new AirrsModels.HotlineContactDTO(
            "hotline-pnp-177",
            "PNP Women and Children Protection Center",
            "177",
            "24/7 Hotline",
            "Philippine National Police",
            "Dedicated PNP hotline for gender-based violence, harassment, and child protection concerns."
        ),
        new AirrsModels.HotlineContactDTO(
            "hotline-aleng-pulis",
            "Aleng Pulis Hotline",
            "0919 777 7377",
            "24/7 Call & SMS",
            "PNP WCPC Direct Desk",
            "Direct assistance and guidance for women and survivors of street or domestic harassment."
        ),
        new AirrsModels.HotlineContactDTO(
            "hotline-bsu-security",
            "BSU Alangilan Campus Security Office",
            "(043) 425-0139 loc. 2100",
            "24/7 Campus Duty",
            "Campus Gates & Walkways",
            "Immediate campus patrol dispatch, gate assistance, and campus lighting/hazard checks."
        ),
        new AirrsModels.HotlineContactDTO(
            "hotline-gad",
            "BSU Gender and Development (GAD) Office",
            "(043) 425-0139 loc. 2240",
            "Mon–Fri · 8:00 AM – 5:00 PM",
            "Campus Safe Spaces & Counseling",
            "Confidential Safe Spaces Act guidance, psychosocial referrals, and formal CODI intake."
        ),
        new AirrsModels.HotlineContactDTO(
            "hotline-vaw",
            "Barangay Alangilan VAW Desk",
            "(043) 425-0812",
            "Daily Desk Hours",
            "Barangay Perimeter & Commercial Strip",
            "Community protection orders, local street lighting escalation, and barangay tanod coordination."
        )
    );
}

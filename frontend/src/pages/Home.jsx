import { useState, useEffect, useRef } from "react";
import { Link, useNavigate } from "react-router-dom";
import Navbar from "@/components/Navbar";
import { InfiniteMovingCards } from
    "@/components/ui/infinite-moving-cards";
import { StickyScroll } from
    "@/components/ui/sticky-scroll-reveal";
import { useAppStore } from "../app/store";
import { searchWorkers } from "../services/ragApi";
import {
    Wrench, Zap, Wind, Hammer,
    Paintbrush, SprayCan, Home,
    Search, Shield, Clock, Star,
    MapPin, Briefcase, ChevronRight,
    Bot, AlertCircle,
} from "lucide-react";

/* ─── Brand name split ─── */
const BRAND      = "ServiceConnect".split("");
const BRAND_BREAK = 7;

/* ─── Category mock data ─── */
const MOCK_CATEGORIES = [
    { id: 1, name: "Plumbing",    icon: Wrench,     description: "Leaks, pipes & fixtures" },
    { id: 2, name: "Electrical",  icon: Zap,        description: "Wiring, panels & lighting" },
    { id: 3, name: "HVAC",        icon: Wind,       description: "AC, heating & ventilation" },
    { id: 4, name: "Carpentry",   icon: Hammer,     description: "Cabinets, doors & wood" },
    { id: 5, name: "Painting",    icon: Paintbrush, description: "Interior & exterior walls" },
    { id: 6, name: "Cleaning",    icon: SprayCan,   description: "Deep clean & post-construction" },
    { id: 7, name: "Roofing",     icon: Home,       description: "Tiles, leaks & roof repair" },
];

const TRUST = [
    { icon: Shield, label: "Verified Pros",    sub: "Every worker is ID & quality checked" },
    { icon: Clock,  label: "Fast Matching",    sub: "Matched to a pro in under 5 minutes" },
    { icon: Star,   label: "Rated & Reviewed", sub: "Real reviews from real homeowners" },
];

const CATEGORY_STICKY_CONTENT = MOCK_CATEGORIES.map((cat) => {
    const Icon = cat.icon;
    return {
        title:       cat.name,
        description: cat.description,
        tag:         "Verified category",
        tagIcon:     Shield,
        content: (
            <div style={{
                borderRadius: 14,
                border: "1px solid rgba(255,255,255,0.08)",
                background: "linear-gradient(180deg,#0d1f1f 0%,#0a1818 100%)",
                padding: "20px",
                minHeight: 270,
                display: "flex",
                flexDirection: "column",
                justifyContent: "space-between",
            }}>
                <div style={{
                    width: 46, height: 46, borderRadius: 12,
                    background: "rgba(232,197,71,0.1)",
                    display: "flex", alignItems: "center",
                    justifyContent: "center", marginBottom: "16px",
                }}>
                    <Icon size={22} color="#e8c547" strokeWidth={1.8} />
                </div>
                <div>
                    <h4 style={{
                        fontFamily: "'Cormorant Garamond', serif",
                        fontSize: "30px", color: "#ffffff",
                        marginBottom: "8px", lineHeight: 1.1,
                    }}>
                        {cat.name}
                    </h4>
                    <p style={{ color: "#6f9494", fontSize: "14px", lineHeight: 1.6 }}>
                        {cat.description}
                    </p>
                </div>
                <div style={{
                    marginTop: "20px", fontSize: "12px",
                    color: "#e8c547", fontWeight: 700,
                    letterSpacing: "0.08em", textTransform: "uppercase",
                }}>
                    ServiceConnect Trusted Network
                </div>
            </div>
        ),
    };
});

// ─── Worker Card Component ─────────────────────────────────
function WorkerCard({ worker, index }) {
    return (
        <div
            style={{
                background: "rgba(13,26,26,0.9)",
                border: "1px solid rgba(255,255,255,0.07)",
                borderRadius: 16,
                padding: "20px",
                transition: "border-color 0.2s, transform 0.2s",
                cursor: "default",
                animation: `fadeSlideUp 0.4s ease ${index * 0.1}s both`,
            }}
            onMouseEnter={(e) => {
                e.currentTarget.style.borderColor =
                    "rgba(232,197,71,0.35)";
                e.currentTarget.style.transform =
                    "translateY(-2px)";
            }}
            onMouseLeave={(e) => {
                e.currentTarget.style.borderColor =
                    "rgba(255,255,255,0.07)";
                e.currentTarget.style.transform =
                    "translateY(0)";
            }}
        >
            {/* Avatar + Name row */}
            <div style={{
                display: "flex",
                alignItems: "center",
                gap: 12,
                marginBottom: 14,
            }}>
                <div style={{
                    width: 44, height: 44,
                    borderRadius: "50%",
                    background: "rgba(232,197,71,0.12)",
                    border: "1px solid rgba(232,197,71,0.3)",
                    display: "flex", alignItems: "center",
                    justifyContent: "center",
                    fontSize: 18, fontWeight: 800,
                    color: "#e8c547", flexShrink: 0,
                }}>
                    {(worker.workerName || "?")
                        .charAt(0).toUpperCase()}
                </div>
                <div>
                    <p style={{
                        color: "#ffffff", fontSize: 14,
                        fontWeight: 700, margin: 0,
                    }}>
                        {worker.workerName || "—"}
                    </p>
                    <span style={{
                        fontSize: 11, fontWeight: 700,
                        color: "#e8c547",
                        background: "rgba(232,197,71,0.1)",
                        padding: "2px 8px",
                        borderRadius: 20,
                    }}>
                        {worker.category || "Professional"}
                    </span>
                </div>
            </div>

            {/* Info pills */}
            <div style={{
                display: "flex",
                flexWrap: "wrap",
                gap: 8,
                marginBottom: 14,
            }}>
                {worker.city && (
                    <span style={{
                        display: "flex", alignItems: "center",
                        gap: 4, fontSize: 11,
                        color: "#6f9494",
                    }}>
                        <MapPin size={11} />
                        {worker.city}
                    </span>
                )}
                {worker.experience && (
                    <span style={{
                        display: "flex", alignItems: "center",
                        gap: 4, fontSize: 11,
                        color: "#6f9494",
                    }}>
                        <Briefcase size={11} />
                        {worker.experience}
                    </span>
                )}
            </div>

            {/* Match reason badge */}
            <div style={{
                fontSize: 11,
                color: "#4a7070",
                background: "rgba(255,255,255,0.03)",
                border: "1px solid rgba(255,255,255,0.06)",
                borderRadius: 8,
                padding: "6px 10px",
                marginBottom: worker.matchedReviews?.length
                    ? 12 : 0,
            }}>
                {worker.matchReason || "Matched"}
            </div>

            {/* Top review snippet */}
            {worker.matchedReviews?.[0] && (
                <div style={{
                    marginTop: 8,
                    padding: "10px 12px",
                    background: "rgba(232,197,71,0.04)",
                    borderLeft: "2px solid rgba(232,197,71,0.3)",
                    borderRadius: "0 8px 8px 0",
                }}>
                    <p style={{
                        color: "#8aacac", fontSize: 11,
                        lineHeight: 1.5, margin: 0,
                        display: "-webkit-box",
                        WebkitLineClamp: 2,
                        WebkitBoxOrient: "vertical",
                        overflow: "hidden",
                    }}>
                        "{worker.matchedReviews[0]
                            .replace(/^Customer review.*?:\s*/i, "")
                            .replace(/Rating:.*$/i, "")
                            .trim()}"
                    </p>
                </div>
            )}
        </div>
    );
}

// ─── Main Component ────────────────────────────────────────
export default function LandingPage() {
    const [searchQuery, setSearchQuery]
        = useState("");
    const [revealed, setRevealed]
        = useState(false);
    const [lettersDone, setLettersDone]
        = useState(false);

    // ── RAG search state ──────────────────────────────────
    const [isSearching, setIsSearching]
        = useState(false);
    const [ragResult, setRagResult]
        = useState(null);  // full RAGResponse
    const [searchError, setSearchError]
        = useState("");
    const resultsRef = useRef(null);

    // ── Auth & role detection ─────────────────────────────
    const isLoggedIn = useAppStore(
        (s) => s.auth.isLoggedIn)
        || Boolean(localStorage.getItem("token"));
    const userRole =
        (localStorage.getItem("role") || "").toUpperCase();
    const isWorker   = userRole.includes("WORKER")
                    || userRole.includes("PROFESSIONAL");
    const isCustomer = userRole.includes("CUSTOMER")
                    || userRole.includes("USER");
    const navigate = useNavigate();

    /* ── Trigger reveal on mount ── */
    useEffect(() => {
        const t = setTimeout(() => setRevealed(true), 200);
        const total = BRAND.length * 55 + 600;
        const t2 = setTimeout(
            () => setLettersDone(true), total);
        return () => { clearTimeout(t); clearTimeout(t2); };
    }, []);

    /* ── RAG Search Handler ── */
    const handleSearch = async (e) => {
        e.preventDefault();

        if (!isLoggedIn) {
            setSearchError(
                "Please log in as a customer first to use AI search."
            );
            return;
        }

        if (!isCustomer) {
            setSearchError(
                "AI search is available only to customers looking for workers."
            );
            return;
        }

        const q = searchQuery.trim();
        if (!q || q.length < 3) {
            setSearchError(
                "Please enter at least 3 characters!");
            return;
        }

        setIsSearching(true);
        setRagResult(null);
        setSearchError("");

        try {
            const data = await searchWorkers(q);
            setRagResult(data);

            // Scroll to results after short delay!
            setTimeout(() => {
                resultsRef.current?.scrollIntoView({
                    behavior: "smooth",
                    block: "start",
                });
            }, 150);

        } catch {
            setSearchError(
                "Search is temporarily unavailable. " +
                "Please try again!");
        } finally {
            setIsSearching(false);
        }
    };

    /* ── Clear results ── */
    const clearResults = () => {
        setRagResult(null);
        setSearchError("");
        setSearchQuery("");
    };

    return (
        <div
            className="min-h-screen flex flex-col"
            style={{
                backgroundColor: "#020b0b",
                color: "#ffffff",
                fontFamily: "'DM Sans', sans-serif",
            }}
        >
            <style>{`
                @import url('https://fonts.googleapis.com/css2?family=DM+Sans:wght@400;500;700;800&family=Cormorant+Garamond:wght@600;700&display=swap');

                @keyframes letterUp {
                    0%   { opacity:0; transform:translateY(32px) skewY(4deg); filter:blur(6px); }
                    60%  { opacity:1; filter:blur(0); }
                    100% { opacity:1; transform:translateY(0) skewY(0deg); filter:blur(0); }
                }

                @keyframes fadeSlideUp {
                    from { opacity:0; transform:translateY(16px); }
                    to   { opacity:1; transform:translateY(0); }
                }

                @keyframes shimmer {
                    0%   { background-position:-400px 0; }
                    100% { background-position:400px 0; }
                }

                @keyframes spin {
                    to { transform:rotate(360deg); }
                }

                @keyframes pulse {
                    0%,100% { opacity:1; }
                    50%     { opacity:0.5; }
                }

                .hero-input:focus {
                    outline:none;
                    box-shadow:0 0 0 2px rgba(232,197,71,0.4);
                }

                .fade-section {
                    opacity:0;
                    transform:translateY(24px);
                    transition:opacity 0.7s ease, transform 0.7s ease;
                }
                .fade-section.visible {
                    opacity:1;
                    transform:translateY(0);
                }
            `}</style>

            {lettersDone && <Navbar />}

            {/* ════════════════════════════════
                HERO SECTION
            ════════════════════════════════ */}
            <section style={{
                position: "relative",
                minHeight: "100vh",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "center",
                overflow: "hidden",
                padding: "0 1.5rem",
            }}>
                <img
                    src="/images/hero.jpg"
                    alt="Home service professional at work"
                    style={{
                        position: "absolute", inset: 0,
                        width: "100%", height: "100%",
                        objectFit: "cover", opacity: 0.52,
                    }}
                />
                <div style={{
                    position: "absolute", inset: 0,
                    background: "linear-gradient(135deg,rgba(6,20,20,0.55) 0%,rgba(10,31,31,0.45) 40%,rgba(6,20,20,0.65) 100%)",
                }} />
                <div style={{
                    position: "absolute", inset: 0,
                    backgroundImage: "linear-gradient(rgba(232,197,71,0.03) 1px,transparent 1px),linear-gradient(90deg,rgba(232,197,71,0.03) 1px,transparent 1px)",
                    backgroundSize: "60px 60px",
                }} />
                <div style={{
                    position: "absolute", inset: 0,
                    background: "radial-gradient(ellipse 80% 60% at 50% 40%,rgba(2,11,11,0.1) 0%,rgba(2,11,11,0.75) 100%)",
                }} />

                {/* Hero content */}
                <div style={{
                    position: "relative", zIndex: 10,
                    textAlign: "center",
                    maxWidth: "800px", width: "100%",
                }}>
                    {/* ── Animated Brand Name ── */}
                    <div
                        aria-label="ServiceConnect"
                        style={{
                            display: "flex",
                            justifyContent: "center",
                            flexWrap: "wrap",
                            gap: 0,
                            marginBottom: "32px",
                            lineHeight: 1,
                        }}
                    >
                        {BRAND.map((char, i) => {
                            const isConnect = i >= BRAND_BREAK;
                            const delay = revealed ? i * 55 : 0;
                            return (
                                <span key={i} style={{
                                    display: "inline-block",
                                    fontFamily: "'Cormorant Garamond', serif",
                                    fontWeight: 700,
                                    fontSize: "clamp(52px,9vw,96px)",
                                    letterSpacing: "-0.03em",
                                    color: isConnect ? "#e8c547" : "#ffffff",
                                    opacity: revealed ? 1 : 0,
                                    animation: revealed
                                        ? `letterUp 0.55s cubic-bezier(0.22,1,0.36,1) ${delay}ms both`
                                        : "none",
                                    width: char === " " ? "0.28em" : undefined,
                                }}>
                                    {char === " " ? "\u00A0" : char}
                                </span>
                            );
                        })}
                    </div>

                    {/* Tagline */}
                    <h1 style={{
                        fontSize: "clamp(16px,2.5vw,22px)",
                        fontWeight: 500,
                        color: "#8aacac",
                        marginBottom: "40px",
                        letterSpacing: "0.04em",
                        textTransform: "uppercase",
                        opacity: lettersDone ? 1 : 0,
                        transform: lettersDone
                            ? "translateY(0)" : "translateY(12px)",
                        transition: "opacity 0.6s ease 0.1s, transform 0.6s ease 0.1s",
                    }}>
                        Find the best local professionals
                    </h1>

                    {/* ── Search Bar ── */}
                    <form
                        onSubmit={handleSearch}
                        style={{
                            display: "flex",
                            gap: "10px",
                            maxWidth: "580px",
                            margin: "0 auto",
                            opacity: lettersDone ? 1 : 0,
                            transform: lettersDone
                                ? "translateY(0)" : "translateY(16px)",
                            transition: "opacity 0.6s ease 0.25s, transform 0.6s ease 0.25s",
                        }}
                    >
                        <div style={{ position: "relative", flex: 1 }}>
                            {isSearching ? (
                                <div style={{
                                    position: "absolute",
                                    left: "14px", top: "50%",
                                    transform: "translateY(-50%)",
                                    width: 16, height: 16,
                                    border: "2px solid rgba(232,197,71,0.3)",
                                    borderTopColor: "#e8c547",
                                    borderRadius: "50%",
                                    animation: "spin 0.7s linear infinite",
                                }} />
                            ) : (
                                <Search size={16} style={{
                                    position: "absolute",
                                    left: "16px", top: "50%",
                                    transform: "translateY(-50%)",
                                    color: "#4a7070",
                                    pointerEvents: "none",
                                }} />
                            )}
                            <input
                                className="hero-input"
                                type="text"
                                placeholder="Describe your problem — e.g. 'my tap is leaking'"
                                value={searchQuery}
                                onChange={(e) =>
                                    setSearchQuery(e.target.value)}
                                disabled={isSearching}
                                style={{
                                    width: "100%",
                                    height: "52px",
                                    paddingLeft: "44px",
                                    paddingRight: "16px",
                                    background: "rgba(13,26,26,0.85)",
                                    border: "1px solid rgba(255,255,255,0.1)",
                                    borderRadius: "12px",
                                    color: "#ffffff",
                                    fontSize: "14px",
                                    transition: "border-color 0.15s",
                                    opacity: isSearching ? 0.7 : 1,
                                }}
                                onFocus={(e) =>
                                    e.currentTarget.style.borderColor =
                                        "rgba(232,197,71,0.5)"
                                }
                                onBlur={(e) =>
                                    e.currentTarget.style.borderColor =
                                        "rgba(255,255,255,0.1)"
                                }
                            />
                        </div>
                        <button
                            type="submit"
                            disabled={isSearching}
                            style={{
                                height: "52px",
                                padding: "0 24px",
                                background: isSearching
                                    ? "#b09830" : "#e8c547",
                                border: "none",
                                borderRadius: "12px",
                                color: "#0d1a1a",
                                fontSize: "14px",
                                fontWeight: 800,
                                cursor: isSearching
                                    ? "not-allowed" : "pointer",
                                whiteSpace: "nowrap",
                                display: "flex",
                                alignItems: "center",
                                gap: "8px",
                                transition: "background 0.15s",
                            }}
                            onMouseEnter={(e) => {
                                if (!isSearching)
                                    e.currentTarget.style.background =
                                        "#d4b33e";
                            }}
                            onMouseLeave={(e) => {
                                if (!isSearching)
                                    e.currentTarget.style.background =
                                        "#e8c547";
                            }}
                        >
                            <Search size={15} />
                            {isSearching ? "Searching..." : "Search"}
                        </button>
                    </form>

                    {/* Error message */}
                    {searchError && (
                        <div style={{
                            display: "flex",
                            alignItems: "center",
                            justifyContent: "center",
                            gap: 6,
                            marginTop: 10,
                            color: "#f87171",
                            fontSize: 12,
                        }}>
                            <AlertCircle size={13} />
                            {searchError}
                        </div>
                    )}

                    {/* Logged-in shortcuts */}
                    {isLoggedIn && (isWorker || isCustomer) && (
                        <div style={{
                            display: "flex",
                            gap: "10px",
                            justifyContent: "center",
                            flexWrap: "wrap",
                            maxWidth: "580px",
                            margin: "14px auto 0",
                            opacity: lettersDone ? 1 : 0,
                            transform: lettersDone
                                ? "translateY(0)" : "translateY(16px)",
                            transition: "opacity 0.6s ease 0.3s, transform 0.6s ease 0.3s",
                        }}>
                            {isWorker && (
                                <button
                                    onClick={() => navigate("/feed")}
                                    style={{ flex: "1 1 180px", minWidth: 0, height: "44px", padding: "0 18px", background: "#e8c547", border: "none", borderRadius: "10px", color: "#0d1a1a", fontSize: "13px", fontWeight: 800, cursor: "pointer", transition: "background 0.15s" }}
                                    onMouseEnter={(e) => e.currentTarget.style.background = "#d4b33e"}
                                    onMouseLeave={(e) => e.currentTarget.style.background = "#e8c547"}
                                >
                                    Browse Worker Feed
                                </button>
                            )}
                            {isCustomer && (
                                <button
                                    onClick={() => navigate("/create-job-request")}
                                    style={{ flex: "1 1 180px", minWidth: 0, height: "44px", padding: "0 18px", background: "#e8c547", border: "none", borderRadius: "10px", color: "#0d1a1a", fontSize: "13px", fontWeight: 800, cursor: "pointer", transition: "background 0.15s" }}
                                    onMouseEnter={(e) => e.currentTarget.style.background = "#d4b33e"}
                                    onMouseLeave={(e) => e.currentTarget.style.background = "#e8c547"}
                                >
                                    Post a Job Request
                                </button>
                            )}
                            <button
                                onClick={() => navigate("/dashboard?tab=jobs")}
                                style={{ flex: "1 1 140px", minWidth: 0, height: "44px", padding: "0 18px", background: "rgba(13,26,26,0.82)", border: "1px solid rgba(255,255,255,0.16)", borderRadius: "10px", color: "#b7d0d0", fontSize: "13px", fontWeight: 700, cursor: "pointer", transition: "border-color 0.15s, color 0.15s" }}
                                onMouseEnter={(e) => { e.currentTarget.style.borderColor = "rgba(232,197,71,0.5)"; e.currentTarget.style.color = "#ffffff"; }}
                                onMouseLeave={(e) => { e.currentTarget.style.borderColor = "rgba(255,255,255,0.16)"; e.currentTarget.style.color = "#b7d0d0"; }}
                            >
                                My Jobs
                            </button>
                        </div>
                    )}

                    {/* Hint text */}
                    <p style={{
                        fontSize: "12px",
                        color: "#3a6060",
                        marginTop: "16px",
                        opacity: lettersDone ? 1 : 0,
                        transition: "opacity 0.6s ease 0.4s",
                    }}>
                        Powered by AI — just describe the issue and we'll find the right pro
                    </p>
                </div>

                {/* Scroll indicator */}
                <div style={{
                    position: "absolute",
                    bottom: "32px",
                    left: "50%",
                    transform: "translateX(-50%)",
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    gap: "6px",
                    opacity: lettersDone ? 0.4 : 0,
                    transition: "opacity 0.6s ease 0.6s",
                }}>
                    <div style={{
                        width: "1px", height: "40px",
                        background: "linear-gradient(to bottom,transparent,#e8c547)",
                    }} />
                </div>
            </section>

            {/* ════════════════════════════════
                RAG SEARCH RESULTS SECTION
                Only renders when search done!
            ════════════════════════════════ */}
            {ragResult && (
                <section
                    ref={resultsRef}
                    style={{
                        background: "#020b0b",
                        padding: "60px 2rem",
                        borderTop: "1px solid rgba(232,197,71,0.15)",
                    }}
                >
                    <div style={{ maxWidth: "1100px", margin: "0 auto" }}>

                        {/* Section header */}
                        <div style={{
                            display: "flex",
                            alignItems: "center",
                            justifyContent: "space-between",
                            marginBottom: 28,
                            flexWrap: "wrap",
                            gap: 12,
                        }}>
                            <div>
                                <p style={{
                                    fontSize: 11, fontWeight: 700,
                                    letterSpacing: "0.18em",
                                    textTransform: "uppercase",
                                    color: "#e8c547",
                                    marginBottom: 6,
                                }}>
                                    AI Search Results
                                </p>
                                <h2 style={{
                                    fontFamily: "'Cormorant Garamond', serif",
                                    fontSize: "clamp(22px,3vw,32px)",
                                    fontWeight: 700, color: "#ffffff",
                                    letterSpacing: "-0.02em", margin: 0,
                                }}>
                                    Results for "{searchQuery}"
                                </h2>
                            </div>
                            <button
                                onClick={clearResults}
                                style={{
                                    background: "transparent",
                                    border: "1px solid rgba(255,255,255,0.1)",
                                    borderRadius: 8,
                                    padding: "8px 14px",
                                    color: "#6f9494",
                                    fontSize: 12,
                                    fontWeight: 600,
                                    cursor: "pointer",
                                    transition: "border-color 0.15s, color 0.15s",
                                }}
                                onMouseEnter={(e) => {
                                    e.currentTarget.style.borderColor =
                                        "rgba(248,113,113,0.35)";
                                    e.currentTarget.style.color = "#f87171";
                                }}
                                onMouseLeave={(e) => {
                                    e.currentTarget.style.borderColor =
                                        "rgba(255,255,255,0.1)";
                                    e.currentTarget.style.color = "#6f9494";
                                }}
                            >
                                Clear results
                            </button>
                        </div>

                        {/* ── NO MATCH STATE ── */}
                        {ragResult.status === "no_match" && (
                            <div style={{
                                textAlign: "center",
                                padding: "48px 24px",
                                background: "rgba(13,26,26,0.6)",
                                border: "1px solid rgba(255,255,255,0.06)",
                                borderRadius: 16,
                            }}>
                                <div style={{
                                    fontSize: 36,
                                    marginBottom: 12,
                                }}>
                                    🔍
                                </div>
                                <p style={{
                                    color: "#8aacac",
                                    fontSize: 14,
                                    lineHeight: 1.6,
                                    maxWidth: 400,
                                    margin: "0 auto",
                                }}>
                                    {ragResult.answer}
                                </p>
                            </div>
                        )}

                        {/* ── SUCCESS / FALLBACK STATE ── */}
                        {(ragResult.status === "success"
                            || ragResult.status === "fallback")
                            && (
                            <>
                                {/* AI Answer Card */}
                                {ragResult.answer && (
                                    <div style={{
                                        background: "rgba(13,26,26,0.9)",
                                        border: "1px solid rgba(232,197,71,0.2)",
                                        borderRadius: 16,
                                        padding: "24px",
                                        marginBottom: 28,
                                        animation: "fadeSlideUp 0.4s ease both",
                                    }}>
                                        {/* Header */}
                                        <div style={{
                                            display: "flex",
                                            alignItems: "center",
                                            gap: 10,
                                            marginBottom: 14,
                                        }}>
                                            <div style={{
                                                width: 32, height: 32,
                                                borderRadius: "50%",
                                                background: "rgba(232,197,71,0.12)",
                                                border: "1px solid rgba(232,197,71,0.3)",
                                                display: "flex",
                                                alignItems: "center",
                                                justifyContent: "center",
                                            }}>
                                                <Bot size={16} color="#e8c547" />
                                            </div>
                                            <div>
                                                <p style={{
                                                    color: "#e8c547",
                                                    fontSize: 12,
                                                    fontWeight: 700,
                                                    letterSpacing: "0.08em",
                                                    textTransform: "uppercase",
                                                    margin: 0,
                                                }}>
                                                    AI Recommendation
                                                </p>
                                                <p style={{
                                                    color: "#4a7070",
                                                    fontSize: 10,
                                                    margin: 0,
                                                }}>
                                                    Grounded in verified worker data
                                                </p>
                                            </div>
                                        </div>

                                        {/* Divider */}
                                        <div style={{
                                            height: 1,
                                            background: "rgba(232,197,71,0.1)",
                                            marginBottom: 14,
                                        }} />

                                        {/* Answer text */}
                                        <p style={{
                                            color: "#b7d0d0",
                                            fontSize: 14,
                                            lineHeight: 1.7,
                                            margin: 0,
                                        }}>
                                            {ragResult.answer}
                                        </p>

                                        {/* Stats row */}
                                        <div style={{
                                            display: "flex",
                                            gap: 16,
                                            marginTop: 14,
                                            flexWrap: "wrap",
                                        }}>
                                            <span style={{
                                                fontSize: 11,
                                                color: "#3a6060",
                                            }}>
                                                ⚡ {ragResult.latencyMs}ms
                                            </span>
                                            <span style={{
                                                fontSize: 11,
                                                color: "#3a6060",
                                            }}>
                                                👥 {ragResult.workerCount} worker{ragResult.workerCount !== 1 ? "s" : ""} found
                                            </span>
                                        </div>
                                    </div>
                                )}

                                {/* Worker Cards Grid */}
                                {ragResult.workers?.length > 0 && (
                                    <>
                                        <p style={{
                                            fontSize: 11,
                                            fontWeight: 700,
                                            letterSpacing: "0.1em",
                                            textTransform: "uppercase",
                                            color: "#4a7070",
                                            marginBottom: 16,
                                        }}>
                                            Matched Professionals
                                        </p>
                                        <div style={{
                                            display: "grid",
                                            gridTemplateColumns:
                                                "repeat(auto-fill, minmax(280px, 1fr))",
                                            gap: 16,
                                        }}>
                                            {ragResult.workers.map(
                                                (worker, i) => (
                                                <WorkerCard
                                                    key={worker.workerId}
                                                    worker={worker}
                                                    index={i}
                                                />
                                            ))}
                                        </div>

                                        {/* CTA to post job */}
                                        <div style={{
                                            marginTop: 28,
                                            textAlign: "center",
                                        }}>
                                            <p style={{
                                                color: "#4a7070",
                                                fontSize: 13,
                                                marginBottom: 12,
                                            }}>
                                                Found the right professional?
                                            </p>
                                            <button
                                                onClick={() => navigate(
                                                    isLoggedIn
                                                        ? "/create-job-request"
                                                        : "/signup"
                                                )}
                                                style={{
                                                    display: "inline-flex",
                                                    alignItems: "center",
                                                    gap: 8,
                                                    background: "#e8c547",
                                                    border: "none",
                                                    borderRadius: 10,
                                                    padding: "12px 24px",
                                                    color: "#0d1a1a",
                                                    fontSize: 14,
                                                    fontWeight: 800,
                                                    cursor: "pointer",
                                                    transition: "background 0.15s",
                                                }}
                                                onMouseEnter={(e) =>
                                                    e.currentTarget.style.background =
                                                        "#d4b33e"
                                                }
                                                onMouseLeave={(e) =>
                                                    e.currentTarget.style.background =
                                                        "#e8c547"
                                                }
                                            >
                                                {isLoggedIn
                                                    ? "Post a Job Request"
                                                    : "Sign up to post a job"
                                                }
                                                <ChevronRight size={16} />
                                            </button>
                                        </div>
                                    </>
                                )}
                            </>
                        )}
                    </div>
                </section>
            )}

            {/* ════════════════════════════════
                TRUST BADGES — unchanged!
            ════════════════════════════════ */}
            <section style={{
                background: "#060f0f",
                borderTop: "1px solid rgba(255,255,255,0.05)",
                borderBottom: "1px solid rgba(255,255,255,0.05)",
                padding: "40px 2rem",
            }}>
                <div style={{ maxWidth: "1100px", margin: "0 auto" }}>
                    <InfiniteMovingCards
                        items={TRUST.map(({ icon, label, sub }) => ({
                            icon, title: label, description: sub,
                        }))}
                        direction="left"
                        speed="normal"
                        pauseOnHover={true}
                    />
                </div>
            </section>

            {/* ════════════════════════════════
                CATEGORIES — unchanged!
            ════════════════════════════════ */}
            <section style={{ padding: "80px 2rem", background: "#020b0b" }}>
                <div style={{ maxWidth: "1100px", margin: "0 auto" }}>
                    <div style={{ marginBottom: "48px", textAlign: "center" }}>
                        <p style={{ fontSize: "11px", fontWeight: 700, letterSpacing: "0.18em", textTransform: "uppercase", color: "#e8c547", marginBottom: "10px" }}>
                            What we cover
                        </p>
                        <h2 style={{ fontFamily: "'Cormorant Garamond', serif", fontSize: "clamp(28px,4vw,42px)", fontWeight: 700, color: "#ffffff", letterSpacing: "-0.02em" }}>
                            Service Categories
                        </h2>
                        <p style={{ fontSize: "14px", color: "#5a8080", marginTop: "10px" }}>
                            7 verified trade categories — AI routes your request to the right expert
                        </p>
                    </div>
                    <StickyScroll content={CATEGORY_STICKY_CONTENT} />
                </div>
            </section>

            {/* ════════════════════════════════
                CTA BANNER — unchanged!
            ════════════════════════════════ */}
            <section style={{ padding: "72px 2rem", background: "#060f0f", borderTop: "1px solid rgba(255,255,255,0.05)", textAlign: "center" }}>
                <div style={{ maxWidth: "560px", margin: "0 auto" }}>
                    {isLoggedIn && isWorker && (
                        <>
                            <h2 style={{ fontFamily: "'Cormorant Garamond', serif", fontSize: "clamp(26px,3.5vw,38px)", fontWeight: 700, color: "#ffffff", marginBottom: "14px", letterSpacing: "-0.02em" }}>
                                Ready to find your next job?
                            </h2>
                            <p style={{ fontSize: "14px", color: "#5a8080", marginBottom: "28px", lineHeight: 1.7 }}>
                                Browse open job requests from customers near you and send your quote.
                            </p>
                        </>
                    )}
                    {isLoggedIn && isCustomer && (
                        <>
                            <h2 style={{ fontFamily: "'Cormorant Garamond', serif", fontSize: "clamp(26px,3.5vw,38px)", fontWeight: 700, color: "#ffffff", marginBottom: "14px", letterSpacing: "-0.02em" }}>
                                Got a problem at home?
                            </h2>
                            <p style={{ fontSize: "14px", color: "#5a8080", marginBottom: "28px", lineHeight: 1.7 }}>
                                Describe it in plain language. Our AI instantly routes your request to the right vetted professional near you.
                            </p>
                        </>
                    )}
                    {!isLoggedIn && (
                        <>
                            <h2 style={{ fontFamily: "'Cormorant Garamond', serif", fontSize: "clamp(26px,3.5vw,38px)", fontWeight: 700, color: "#ffffff", marginBottom: "14px", letterSpacing: "-0.02em" }}>
                                Got a problem at home?
                            </h2>
                            <p style={{ fontSize: "14px", color: "#5a8080", marginBottom: "28px", lineHeight: 1.7 }}>
                                Describe it in plain language. Our AI instantly routes your request to the right vetted professional near you.
                            </p>
                            <div style={{ display: "flex", gap: "12px", justifyContent: "center", flexWrap: "wrap" }}>
                                <Link to="/signup">
                                    <button style={{ background: "#e8c547", border: "none", borderRadius: "10px", padding: "12px 28px", color: "#0d1a1a", fontSize: "14px", fontWeight: 800, cursor: "pointer" }}
                                        onMouseEnter={(e) => e.currentTarget.style.background = "#d4b33e"}
                                        onMouseLeave={(e) => e.currentTarget.style.background = "#e8c547"}
                                    >
                                        Get started — it's free
                                    </button>
                                </Link>
                                <Link to="/login">
                                    <button style={{ background: "transparent", border: "1px solid rgba(255,255,255,0.12)", borderRadius: "10px", padding: "12px 28px", color: "#8aacac", fontSize: "14px", fontWeight: 600, cursor: "pointer" }}
                                        onMouseEnter={(e) => e.currentTarget.style.borderColor = "rgba(232,197,71,0.35)"}
                                        onMouseLeave={(e) => e.currentTarget.style.borderColor = "rgba(255,255,255,0.12)"}
                                    >
                                        Already have an account
                                    </button>
                                </Link>
                            </div>
                        </>
                    )}
                </div>
            </section>

            {/* ════════════════════════════════
                FOOTER — unchanged!
            ════════════════════════════════ */}
            <footer style={{ background: "#020b0b", borderTop: "1px solid rgba(255,255,255,0.06)", padding: "56px 2rem 28px" }}>
                <div style={{ maxWidth: "1100px", margin: "0 auto" }}>
                    <div style={{ display: "grid", gridTemplateColumns: "1.8fr 1fr 1fr", gap: "48px", paddingBottom: "48px", borderBottom: "1px solid rgba(255,255,255,0.06)" }}>
                        <div>
                            <div style={{ display: "flex", alignItems: "center", gap: "9px", marginBottom: "14px" }}>
                                <div style={{ width: 28, height: 28, borderRadius: "7px", background: "#e8c547", display: "flex", alignItems: "center", justifyContent: "center", flexShrink: 0 }}>
                                    <Wrench size={14} color="#0d1a1a" strokeWidth={2.5} />
                                </div>
                                <span style={{ fontWeight: 800, fontSize: "15px", letterSpacing: "-0.03em", color: "#fff" }}>
                                    Service<span style={{ color: "#e8c547" }}>Connect</span>
                                </span>
                            </div>
                            <p style={{ fontSize: "13px", color: "#3a6060", lineHeight: 1.7, maxWidth: "260px" }}>
                                AI-powered local service marketplace connecting homeowners with vetted professionals across Gujarat.
                            </p>
                            <div style={{ display: "flex", flexWrap: "wrap", gap: "8px", marginTop: "20px" }}>
                                {["Verified pros", "AI-matched", "Rated & reviewed"].map((t) => (
                                    <span key={t} style={{ fontSize: "11px", fontWeight: 600, color: "#4a7070", background: "rgba(255,255,255,0.03)", border: "1px solid rgba(255,255,255,0.07)", borderRadius: "20px", padding: "4px 10px" }}>
                                        {t}
                                    </span>
                                ))}
                            </div>
                        </div>
                        <div>
                            <p style={{ fontSize: "10px", fontWeight: 700, letterSpacing: "0.14em", textTransform: "uppercase", color: "#e8c547", marginBottom: "18px" }}>Platform</p>
                            <nav style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
                                {[{ label: "Services", to: "/services" }, { label: "How it works", to: "/how-it-works" }, { label: "Post a job", to: "/create-job" }, { label: "Find a pro", to: "/signup" }].map(({ label, to }) => (
                                    <Link key={label} to={to} style={{ fontSize: "13px", color: "#4a7070", textDecoration: "none", fontWeight: 500, transition: "color 0.15s", width: "fit-content" }}
                                        onMouseEnter={(e) => e.currentTarget.style.color = "#e8c547"}
                                        onMouseLeave={(e) => e.currentTarget.style.color = "#4a7070"}
                                    >
                                        {label}
                                    </Link>
                                ))}
                            </nav>
                        </div>
                        <div>
                            <p style={{ fontSize: "10px", fontWeight: 700, letterSpacing: "0.14em", textTransform: "uppercase", color: "#e8c547", marginBottom: "18px" }}>Company</p>
                            <nav style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
                                {[{ label: "About", to: "/about" }, { label: "Contact", to: "/contact" }, { label: "Privacy", to: "/" }, { label: "Terms", to: "/" }].map((item) => (
                                    <Link key={item.label} to={item.to} style={{ fontSize: "13px", color: "#4a7070", textDecoration: "none", fontWeight: 500, transition: "color 0.15s", width: "fit-content" }}
                                        onMouseEnter={(e) => e.currentTarget.style.color = "#e8c547"}
                                        onMouseLeave={(e) => e.currentTarget.style.color = "#4a7070"}
                                    >
                                        {item.label}
                                    </Link>
                                ))}
                            </nav>
                        </div>
                    </div>
                    <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: "12px", paddingTop: "24px" }}>
                        <p style={{ fontSize: "12px", color: "#2a4040" }}>
                            © {new Date().getFullYear()} ServiceConnect. All rights reserved.
                        </p>
                        <p style={{ fontSize: "12px", color: "#2a4040" }}>
                            Built with React · Spring Boot · RAG
                        </p>
                    </div>
                </div>
            </footer>
        </div>
    );
}
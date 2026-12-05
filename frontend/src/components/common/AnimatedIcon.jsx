import React, { useState, useEffect } from 'react';
import {
  Sparkles,
  CircleDollarSign,
  Truck,
  Trophy,
  Flame,
  CheckCircle2,
  AlertTriangle,
  Bell,
  Sprout,
  TrendingUp,
  ShieldCheck,
  Calendar,
  Package,
  HeartHandshake,
  Star,
  Clock,
  BookOpen,
  Warehouse,
  Rocket
} from 'lucide-react';

// Google Noto Animated Emoji CDN (animated WebP, lightweight, zero runtime JS)
const NOTO_BASE = 'https://fonts.gstatic.com/s/e/notoemoji/latest';

const ICON_MAP = {
  pig: { code: '1f437', fallback: Warehouse, color: 'text-pink-500' },
  pigBody: { code: '1f416', fallback: Warehouse, color: 'text-pink-500' },
  money: { code: '1f4b0', fallback: CircleDollarSign, color: 'text-amber-500' },
  coin: { code: '1fa99', fallback: CircleDollarSign, color: 'text-amber-500' },
  truck: { code: '1f69b', fallback: Truck, color: 'text-emerald-600' },
  trophy: { code: '1f3c6', fallback: Trophy, color: 'text-amber-500' },
  fire: { code: '1f525', fallback: Flame, color: 'text-orange-500' },
  check: { code: '2705', fallback: CheckCircle2, color: 'text-emerald-600' },
  warning: { code: '26a0_fe0f', fallback: AlertTriangle, color: 'text-amber-500' },
  siren: { code: '1f6a8', fallback: AlertTriangle, color: 'text-rose-500' },
  bell: { code: '1f514', fallback: Bell, color: 'text-amber-500' },
  seedling: { code: '1f331', fallback: Sprout, color: 'text-emerald-600' },
  chart: { code: '1f4c8', fallback: TrendingUp, color: 'text-emerald-600' },
  shield: { code: '1f6e1_fe0f', fallback: ShieldCheck, color: 'text-emerald-600' },
  sparkles: { code: '2728', fallback: Sparkles, color: 'text-amber-400' },
  star: { code: '1f31f', fallback: Star, color: 'text-amber-400' },
  party: { code: '1f389', fallback: Sparkles, color: 'text-rose-500' },
  wave: { code: '1f44b', fallback: HeartHandshake, color: 'text-amber-500' },
  rocket: { code: '1f680', fallback: Rocket, color: 'text-emerald-600' },
  clock: { code: '23f0', fallback: Clock, color: 'text-sky-600' },
  calendar: { code: '1f4c5', fallback: Calendar, color: 'text-emerald-700' },
  package: { code: '1f4e6', fallback: Package, color: 'text-amber-600' },
  ledger: { code: '1f4d7', fallback: BookOpen, color: 'text-emerald-700' },
  heart: { code: '1f49a', fallback: HeartHandshake, color: 'text-emerald-500' },
};

const AnimatedIcon = ({
  name = 'sparkles',
  size = 28,
  className = '',
  fallbackClassName = '',
  label
}) => {
  const [failed, setFailed] = useState(false);
  const [reducedMotion, setReducedMotion] = useState(false);

  useEffect(() => {
    if (typeof window !== 'undefined' && window.matchMedia) {
      const mq = window.matchMedia('(prefers-reduced-motion: reduce)');
      setReducedMotion(mq.matches);
    }
  }, []);

  const entry = ICON_MAP[name] || ICON_MAP.sparkles;
  const FallbackIcon = entry.fallback;

  if (failed || reducedMotion) {
    return (
      <FallbackIcon
        size={Math.round(size * 0.8)}
        className={`${entry.color} shrink-0 ${fallbackClassName} ${className}`}
        aria-hidden={label ? undefined : 'true'}
        aria-label={label}
      />
    );
  }

  return (
    <img
      src={`${NOTO_BASE}/${entry.code}/512.webp`}
      alt={label || ''}
      aria-hidden={label ? undefined : 'true'}
      width={size}
      height={size}
      loading="lazy"
      decoding="async"
      onError={() => setFailed(true)}
      style={{ width: size, height: size }}
      className={`object-contain select-none shrink-0 pointer-events-none ${className}`}
    />
  );
};

export default AnimatedIcon;

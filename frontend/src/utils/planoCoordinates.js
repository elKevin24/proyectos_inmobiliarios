/**
 * Conversiones de coordenadas del plano (Fase 2).
 *
 * Sistema del plano: CRS.Simple centrado en (0,0) con alto = 100 unidades
 * (lat ∈ [-50, 50]) y ancho proporcional a la imagen (lng ∈ [-ancho/2, ancho/2]).
 * Los puntos persistidos usan { x: lng, y: lat }; Leaflet usa [lat, lng].
 */

/** Convierte píxeles de imagen (salida del CV: origen arriba-izquierda) a puntos del plano. */
export function cvPixelsToPlano(puntosPx, imageDims) {
  if (!imageDims || !puntosPx?.length) return [];
  const plotWidth = 100 * (imageDims.width / imageDims.height);
  return puntosPx.map((p) => ({
    x: (p.x / imageDims.width - 0.5) * plotWidth,
    y: (0.5 - p.y / imageDims.height) * 100,
  }));
}

/** Punto persistido {x,y} → posición Leaflet [lat, lng]. */
export function planoPointToLatLng(punto) {
  return [punto.y, punto.x];
}

/** LatLng de Leaflet → punto persistido {x,y}. */
export function latLngToPlanoPoint(latlng) {
  return { x: latlng.lng, y: latlng.lat };
}

/** Radio de un círculo definido por [centro, puntoDelBorde] en unidades del plano. */
export function circleRadius(puntos) {
  if (!puntos || puntos.length < 2) return 0;
  return Math.hypot(puntos[1].x - puntos[0].x, puntos[1].y - puntos[0].y);
}

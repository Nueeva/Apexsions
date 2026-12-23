# Dokumentasi Teknis ApexsionsFishing

Dokumentasi lengkap dan terbaru modul **`ApexsionsFishing`** dikelola terpusat di:
- Manual utama: [`docs/APEXSIONS_FISHING.md`](../../../docs/APEXSIONS_FISHING.md)
- Katalog PlaceholderAPI: [`docs/placeholders/ApexsionsFishing.md`](../../../docs/placeholders/ApexsionsFishing.md)

## Struktur Berkas Konfigurasi (`plugins/ApexsionsFishing/`)

```text
plugins/ApexsionsFishing/
├── config.yml        # Pengaturan AFK fishing, kedalaman air, batas vault, prefix & pesan
├── loot.yml          # 48 spesies ikan Fisch V3 6-tier (CMD 3001-3048, Water/Lava/Void), sampah laut, dan harta karun ber-enchant
├── rods.yml          # Katalog 15 pancingan 3D (3-class Hybrid Auto-Catch, enchantment & syarat level)
├── baits.yml         # Paket kuota umpan virtual (cache in-memory)
├── vault-prices.yml  # Harga ekspansi brankas halaman 2-30 (cache in-memory)
├── zones.yml         # Definisi zona memancing WorldEdit
└── userdata/         # Data pemain (<uuid>.yml) disimpan secara asynchronous ter-debounce
```

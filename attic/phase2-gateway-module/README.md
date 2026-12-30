# mp-gateway module (archived)

v1 is a private single-tenant, single-process product. The gateway was only a
router (no auth filter) and required Nacos service discovery. It is archived so
`mp-system` can run without Nacos.

If the product later splits services or needs a public edge, reintroduce a
gateway with an explicit auth filter, CORS, rate limiting and tests — do not
restore this stub as-is.

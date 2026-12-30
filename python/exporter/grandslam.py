"""Identify the calling app in FindMy's Grand Slam requests."""

from findmy.reports.anisette import BaseAnisetteProvider


class AppAnisetteProvider(BaseAnisetteProvider):
    app_name: str

    async def get_cpd(self, user_id: str, device_id: str, serial: str | None = None) -> dict[str, str]:
        # Grand Slam reads the caller from cpd on both init and complete (#346).
        cpd = await super().get_cpd(user_id, device_id, serial)
        cpd["capp"] = self.app_name
        return cpd

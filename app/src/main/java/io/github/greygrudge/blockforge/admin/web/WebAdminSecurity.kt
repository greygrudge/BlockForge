package io.github.greygrudge.blockforge.admin.web

import io.github.greygrudge.blockforge.auth.WebAuthSession
import io.github.greygrudge.blockforge.auth.WebSessionManager

typealias AdminSession = WebAuthSession

class WebAdminSecurity : WebSessionManager()
